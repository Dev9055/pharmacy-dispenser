package hospital.pharmacy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

// HTTP Server
public class PharmacyWebServer {
    private final PharmacyInventory inventory;
    private final int port;
    private final File webappDir;
    private HttpServer server;

    private static class UserSession {
        final String sessionId;
        final String fullName;
        final String email;
        int dispenseCount = 0;

        UserSession(String sessionId, String fullName, String email) {
            this.sessionId = sessionId;
            this.fullName = fullName;
            this.email = email;
        }
    }

    private final Map<String, UserSession> activeSessions = new ConcurrentHashMap<>();

    public PharmacyWebServer(PharmacyInventory inventory, int port) {
        this.inventory = inventory;
        this.port = port;
        this.webappDir = new File(PharmacyDatabase.resolveProjectDir(), "webapp");
    }

    public int getPort() {
        return this.port;
    }

    public void start() throws IOException {
        PharmacyDatabase.initDatabase();
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        // Routes
        server.createContext("/", this::serveStaticFile);
        server.createContext("/auth-servlet", this::handleAuthServlet);
        server.createContext("/pharmacy-servlet", exchange -> {
            try {
                UserSession session = getAuthenticatedSession(exchange);
                if (session == null) {
                    sendJson(exchange, 401, "{\"success\":false,\"authRequired\":true,\"message\":\"Please sign in first.\"}");
                    return;
                }

                String method = exchange.getRequestMethod();
                if ("GET".equalsIgnoreCase(method)) {
                    doGet(exchange, session);
                } else if ("POST".equalsIgnoreCase(method)) {
                    doPost(exchange, session);
                } else {
                    sendJson(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"success\":false,\"message\":\"Server error: " + esc(e.getMessage()) + "\"}");
            }
        });

        server.start();
    }

    private void handleAuthServlet(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                UserSession sess = getAuthenticatedSession(exchange);
                if (sess != null) {
                    sendJson(exchange, 200, "{\"authenticated\":true,\"userName\":\"" + esc(sess.fullName) + "\",\"email\":\"" + esc(sess.email) + "\"}");
                } else {
                    sendJson(exchange, 200, "{\"authenticated\":false,\"dbEngine\":\"" + esc(PharmacyDatabase.getActiveEngineLabel()) + "\"}");
                }
                return;
            }

            if (!"POST".equalsIgnoreCase(method)) {
                sendJson(exchange, 405, "{\"success\":false,\"message\":\"Use POST for authentication.\"}");
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> params = parseFormParams(body);
            String action = params.getOrDefault("action", "").trim();

            if ("register".equalsIgnoreCase(action)) {
                String fullName = params.getOrDefault("fullName", "").trim();
                String email = params.getOrDefault("email", "").trim().toLowerCase();
                String password = params.getOrDefault("password", "");

                if (fullName.length() < 2) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Please enter your full name (at least 2 characters).\"}");
                    return;
                }
                if (!email.contains("@") || !email.contains(".")) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Please enter a valid email address.\"}");
                    return;
                }
                if (password.length() < 6) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Password must be at least 6 characters long.\"}");
                    return;
                }

                boolean created = PharmacyDatabase.registerUser(fullName, email, password);
                if (!created) {
                    sendJson(exchange, 409, "{\"success\":false,\"message\":\"An account with this email already exists. Try signing in.\"}");
                    return;
                }

                UserSession sess = createSessionForUser(fullName, email);
                exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=" + sess.sessionId + "; Path=/; HttpOnly; SameSite=Lax");
                sendJson(exchange, 200, "{\"success\":true,\"sessionId\":\"" + sess.sessionId + "\",\"message\":\"Account created! Redirecting to dashboard...\"}");

            } else if ("login".equalsIgnoreCase(action)) {
                String email = params.getOrDefault("email", "").trim().toLowerCase();
                String password = params.getOrDefault("password", "");

                PharmacyDatabase.UserRecord user = PharmacyDatabase.authenticateUser(email, password);
                if (user == null) {
                    sendJson(exchange, 401, "{\"success\":false,\"message\":\"Invalid email or password.\"}");
                    return;
                }

                UserSession sess = createSessionForUser(user.fullName, user.email);
                exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=" + sess.sessionId + "; Path=/; HttpOnly; SameSite=Lax");
                sendJson(exchange, 200, "{\"success\":true,\"sessionId\":\"" + sess.sessionId + "\",\"message\":\"Welcome back, " + esc(user.fullName) + "!\"}");

            } else if ("logout".equalsIgnoreCase(action)) {
                String sid = extractSessionIdCookie(exchange);
                if (sid != null) {
                    activeSessions.remove(sid);
                }
                exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=; Path=/; Max-Age=0");
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully.\"}");

            } else {
                sendJson(exchange, 400, "{\"success\":false,\"message\":\"Unknown auth action: " + esc(action) + "\"}");
            }
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"success\":false,\"message\":\"Authentication error: " + esc(e.getMessage()) + "\"}");
        }
    }

    private UserSession createSessionForUser(String fullName, String email) {
        String sid = "SESS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        UserSession session = new UserSession(sid, fullName, email);
        activeSessions.put(sid, session);
        return session;
    }

    private String extractSessionIdCookie(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies != null) {
            for (String header : cookies) {
                for (String part : header.split(";")) {
                    String[] kv = part.trim().split("=", 2);
                    if (kv.length == 2 && "JSESSIONID".equals(kv[0].trim())) {
                        return kv[1].trim();
                    }
                }
            }
        }
        String customHeader = exchange.getRequestHeaders().getFirst("X-Session-Id");
        return (customHeader != null && !customHeader.isBlank()) ? customHeader.trim() : null;
    }

    private UserSession getAuthenticatedSession(HttpExchange exchange) {
        String sid = extractSessionIdCookie(exchange);
        return sid == null ? null : activeSessions.get(sid);
    }

    private void doGet(HttpExchange exchange, UserSession session) throws IOException {
        List<MedicalItem> items = inventory.getItems();
        List<Invoice> invoices = PharmacyDatabase.loadAllInvoices();

        double totalRevenue = 0.0;
        int totalUnitsSold = 0;
        for (Invoice inv : invoices) {
            totalRevenue += inv.getTotalAmount();
            totalUnitsSold += inv.getQuantity();
        }
        totalRevenue = Math.round(totalRevenue * 100.0) / 100.0;

        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"sessionId\":\"").append(session.sessionId).append("\",");
        json.append("\"userName\":\"").append(esc(session.fullName)).append("\",");
        json.append("\"userEmail\":\"").append(esc(session.email)).append("\",");
        json.append("\"dbEngine\":\"").append(esc(PharmacyDatabase.getActiveEngineLabel())).append("\",");
        json.append("\"sessionDispenseCount\":").append(session.dispenseCount).append(",");
        json.append("\"totalRestockCost\":").append(inventory.getTotalRestockCost()).append(",");
        json.append("\"totalRevenue\":").append(totalRevenue).append(",");
        json.append("\"totalUnitsSold\":").append(totalUnitsSold).append(",");

        json.append("\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) json.append(",");
            MedicalItem item = items.get(i);
            String type = (item instanceof TabletMedication) ? "Tablet" : "Liquid";
            double unitPrice = (item instanceof TabletMedication) ? 15.0 : 60.0;
            int aiDemand = inventory.predictWeeklyDemand(item);

            json.append("{")
                .append("\"id\":\"").append(esc(item.getMedicationId())).append("\",")
                .append("\"name\":\"").append(esc(item.getName())).append("\",")
                .append("\"type\":\"").append(type).append("\",")
                .append("\"stock\":").append(item.getStockQuantity()).append(",")
                .append("\"dosage\":").append(item.getDosageMg()).append(",")
                .append("\"batch\":\"").append(esc(item.getBatchCode())).append("\",")
                .append("\"storage\":\"").append(esc(item.getStorageType())).append("\",")
                .append("\"cost\":").append(item.calculateRestockCost()).append(",")
                .append("\"unitPrice\":").append(unitPrice).append(",")
                .append("\"aiDemand\":").append(aiDemand)
                .append("}");
        }
        json.append("],");

        json.append("\"invoices\":[");
        for (int i = 0; i < invoices.size(); i++) {
            if (i > 0) json.append(",");
            json.append(invoices.get(i).toJson());
        }
        json.append("]}");

        sendJson(exchange, 200, json.toString());
    }

    private void doPost(HttpExchange exchange, UserSession session) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> params = parseFormParams(body);
        String action = params.getOrDefault("action", "");

        try {
            if ("add".equalsIgnoreCase(action)) {
                String id = params.getOrDefault("id", "").trim();
                String name = params.getOrDefault("name", "").trim();
                int stock = Integer.parseInt(params.getOrDefault("stock", "10").trim());
                double dosage = Double.parseDouble(params.getOrDefault("dosage", "500").trim());
                String batch = params.getOrDefault("batch", "BATCH-01").trim();
                String type = params.getOrDefault("type", "1").trim();
                double extra = Double.parseDouble(params.getOrDefault("extra", "20").trim());

                if (id.isEmpty() || name.isEmpty()) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Error: ID and Name are required.\"}");
                    return;
                }
                if (inventory.findById(id) != null) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Error: Medication ID already exists.\"}");
                    return;
                }

                MedicalItem newItem = "2".equals(type)
                        ? new LiquidMedication(id, name, stock, dosage, batch, extra)
                        : new TabletMedication(id, name, stock, dosage, batch, (int) extra);
                inventory.add(newItem);
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Medication added and saved to database!\"}");

            } else if ("restock".equalsIgnoreCase(action)) {
                String id = params.getOrDefault("id", "").trim();
                int qty = Integer.parseInt(params.getOrDefault("qty", "0").trim());
                MedicalItem item = inventory.findById(id);

                if (item == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Error: Medication ID not found.\"}");
                    return;
                }
                if (qty <= 0) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Error: Restock quantity must be at least 1.\"}");
                    return;
                }

                item.restock(qty);
                inventory.saveUpdatedItem(item);
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Restocked +" + qty + " units of "
                        + esc(item.getName()) + " (New stock: " + item.getStockQuantity() + ").\"}");

            } else if ("dispense".equalsIgnoreCase(action)) {
                String id = params.getOrDefault("id", "").trim();
                String patientName = params.getOrDefault("patientName", "Walk-in Patient").trim();
                int qty = Integer.parseInt(params.getOrDefault("qty", "1").trim());
                MedicalItem item = inventory.findById(id);

                if (item == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Error: Medication ID not found.\"}");
                    return;
                }
                if (qty <= 0) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Error: Quantity must be at least 1.\"}");
                    return;
                }
                if (item.getStockQuantity() < qty) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"Error: Insufficient stock for " + esc(item.getName()) + ".\"}");
                    return;
                }

                if (qty > 1 && item instanceof TabletMedication) {
                    ((TabletMedication) item).dispenseUnit(qty);
                } else {
                    for (int i = 0; i < qty; i++) {
                        item.dispenseUnit();
                    }
                }
                inventory.saveUpdatedItem(item);

                Invoice invoice = Invoice.create(item, qty, patientName);
                PharmacyDatabase.saveInvoice(invoice);

                session.dispenseCount += qty;
                sendJson(exchange, 200,
                        "{\"success\":true,\"message\":\"Dispensed " + qty + " unit(s) of " + esc(item.getName())
                        + " and generated Invoice " + invoice.getInvoiceNo() + "\",\"invoice\":" + invoice.toJson() + "}");

            } else if ("verify".equalsIgnoreCase(action)) {
                String id = params.getOrDefault("id", "").trim();
                double dose = Double.parseDouble(params.getOrDefault("dosage", "0").trim());
                MedicalItem item = inventory.findById(id);

                if (item == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Error: Medication ID not found.\"}");
                    return;
                }
                if (item.verifyDosage(dose)) {
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"SUCCESS: Dosage (" + dose + "mg) matches prescription for " + esc(item.getName()) + ".\"}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"SAFETY ALERT: Dosage mismatch! Expected " + item.getDosageMg() + "mg.\"}");
                }

            } else if ("delete".equalsIgnoreCase(action)) {
                String id = params.getOrDefault("id", "").trim();
                if (inventory.deleteItem(id)) {
                    sendJson(exchange, 200, "{\"success\":true,\"message\":\"Removed medication " + esc(id) + " from database.\"}");
                } else {
                    sendJson(exchange, 404, "{\"success\":false,\"message\":\"Error: Medication ID not found.\"}");
                }

            } else if ("delete_invoice".equalsIgnoreCase(action)) {
                String invNo = params.getOrDefault("invoiceNo", "").trim();
                PharmacyDatabase.deleteInvoice(invNo);
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Deleted invoice " + esc(invNo) + " from billing history.\"}");

            } else if ("ai_safety".equalsIgnoreCase(action)) {
                String model = params.getOrDefault("model", "LOGISTIC");
                double age = Double.parseDouble(params.getOrDefault("age", "40"));
                double weight = Double.parseDouble(params.getOrDefault("weight", "70"));
                double reqDose = Double.parseDouble(params.getOrDefault("reqDose", "500"));
                double stdDose = Double.parseDouble(params.getOrDefault("stdDose", "500"));
                double freq = Double.parseDouble(params.getOrDefault("freq", "2"));
                sendJson(exchange, 200, PharmacyAI.checkPrescriptionSafetyJson(model, age, weight, reqDose, stdDose, freq));

            } else if ("ai_forecast".equalsIgnoreCase(action)) {
                String model = params.getOrDefault("model", "LINEAR");
                int days = Integer.parseInt(params.getOrDefault("days", "14"));
                sendJson(exchange, 200, PharmacyAI.forecastDemandJson(inventory.getItems(), model, days));

            } else if ("ai_cluster".equalsIgnoreCase(action)) {
                String model = params.getOrDefault("model", "KMEANS_PP");
                int k = Integer.parseInt(params.getOrDefault("k", "2"));
                sendJson(exchange, 200, PharmacyAI.clusterInventoryJson(inventory.getItems(), model, k));

            } else {
                sendJson(exchange, 400, "{\"success\":false,\"message\":\"Unknown action.\"}");
            }
        } catch (Exception e) {
            sendJson(exchange, 400, "{\"success\":false,\"message\":\"Invalid input: " + esc(e.getMessage()) + "\"}");
        }
    }

    private void serveStaticFile(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            if ("/favicon.ico".equals(path)) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            if (path.contains("..")) {
                exchange.sendResponseHeaders(403, -1);
                exchange.close();
                return;
            }
            if ("/".equals(path) || path.isEmpty() || "/index.html".equals(path)) {
                if (getAuthenticatedSession(exchange) == null) {
                    exchange.getResponseHeaders().set("Location", "/login.html");
                    exchange.getResponseHeaders().set("Cache-Control", "no-store");
                    exchange.sendResponseHeaders(302, -1);
                    exchange.close();
                    return;
                }
                path = "/index.html";
            } else if ("/login".equals(path) || "/register".equals(path)) {
                path = "/login.html";
            }

            File file = new File(webappDir, path.startsWith("/") ? path.substring(1) : path);
            if (!file.exists() || file.isDirectory()) {
                file = new File(webappDir, "login.html");
            }
            String contentType = file.getName().endsWith(".css") ? "text/css; charset=UTF-8" : "text/html; charset=UTF-8";
            byte[] bytes = Files.readAllBytes(file.toPath());
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } catch (Exception e) {
            byte[] err = ("Server error: " + e.getMessage()).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, err.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(err);
            }
        }
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Map<String, String> parseFormParams(String body) {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.isBlank()) return map;
        for (String pair : body.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
