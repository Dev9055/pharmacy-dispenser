package hospital.pharmacy;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// MySQL JDBC
public class PharmacyDatabase {
    private static String mysqlUrl = "jdbc:mysql://localhost:3306/pharmacy_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true";
    private static String mysqlUser = "root";
    private static String mysqlPassword = "";
    private static boolean initialized = false;
    private static String activeEngineLabel = "MySQL JDBC (Not Connected)";

    public static class UserRecord {
        public final String fullName;
        public final String email;
        public final String role;

        public UserRecord(String fullName, String email, String role) {
            this.fullName = fullName;
            this.email = email;
            this.role = role;
        }
    }

    public static File resolveProjectDir() {
        File cwd = new File(System.getProperty("user.dir"));
        if (new File(cwd, "webapp").isDirectory()) {
            return cwd;
        }
        File nested = new File(cwd, "pharmacy-dispenser");
        if (new File(nested, "webapp").isDirectory()) {
            return nested;
        }
        try {
            File codeLoc = new File(PharmacyDatabase.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File dir = codeLoc.isFile() ? codeLoc.getParentFile() : codeLoc;
            for (int i = 0; i < 4 && dir != null; i++) {
                if (new File(dir, "webapp").isDirectory()) {
                    return dir;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
        }
        return cwd;
    }

    public static String getActiveEngineLabel() {
        return activeEngineLabel;
    }

    public static synchronized void initDatabase() {
        if (initialized) return;
        loadDbConfig();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = getMysqlConnection()) {
                initMysqlSchema(conn);
                activeEngineLabel = "MySQL JDBC (" + mysqlUrl.split("\\?")[0] + ")";
                initialized = true;
                System.out.println("[MySQL] Connected successfully: " + mysqlUrl.split("\\?")[0]);
            }
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "MySQL JDBC Driver not found. Place mysql-connector-j-*.jar inside pharmacy-dispenser/lib/ and run with -cp \".:lib/*\".", e);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Could not connect to MySQL (" + mysqlUrl.split("\\?")[0] + "). Ensure MySQL Server is running and check db.user / db.password in db.properties. Cause: " + e.getMessage(), e);
        }

        // Demo user
        if (findUserByEmail("admin@pharmacy.com") == null) {
            registerUser("Chief Pharmacist", "admin@pharmacy.com", "Admin@123");
        }
    }

    private static void loadDbConfig() {
        Properties props = new Properties();
        File propFile = new File(resolveProjectDir(), "db.properties");
        if (propFile.exists()) {
            try (FileInputStream fis = new FileInputStream(propFile)) {
                props.load(fis);
            } catch (Exception ignored) {
            }
        }
        String envUrl = System.getenv("MYSQL_URL");
        String envUser = System.getenv("MYSQL_USER");
        String envPass = System.getenv("MYSQL_PASSWORD");

        mysqlUrl = envUrl != null ? envUrl : props.getProperty("db.url", mysqlUrl);
        mysqlUser = envUser != null ? envUser : props.getProperty("db.user", mysqlUser);
        mysqlPassword = envPass != null ? envPass : props.getProperty("db.password", mysqlPassword);
    }

    private static Connection getMysqlConnection() throws Exception {
        return DriverManager.getConnection(mysqlUrl, mysqlUser, mysqlPassword);
    }

    private static void initMysqlSchema(Connection conn) throws Exception {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "full_name VARCHAR(120) NOT NULL, " +
                    "email VARCHAR(160) NOT NULL UNIQUE, " +
                    "password_hash VARCHAR(64) NOT NULL, " +
                    "role VARCHAR(40) DEFAULT 'PHARMACIST', " +
                    "created_at VARCHAR(32))");

            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS medications (" +
                    "id VARCHAR(32) PRIMARY KEY, " +
                    "name VARCHAR(150) NOT NULL, " +
                    "type VARCHAR(30) NOT NULL, " +
                    "stock INT NOT NULL, " +
                    "dosage DOUBLE NOT NULL, " +
                    "batch VARCHAR(64) NOT NULL, " +
                    "extra DOUBLE NOT NULL)");

            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS invoices (" +
                    "invoice_no VARCHAR(40) PRIMARY KEY, " +
                    "patient_name VARCHAR(120) NOT NULL, " +
                    "medication_id VARCHAR(32) NOT NULL, " +
                    "medication_name VARCHAR(150) NOT NULL, " +
                    "quantity INT NOT NULL, " +
                    "unit_price DOUBLE NOT NULL, " +
                    "subtotal DOUBLE NOT NULL, " +
                    "gst_amount DOUBLE NOT NULL, " +
                    "total_amount DOUBLE NOT NULL, " +
                    "created_at VARCHAR(32) NOT NULL)");
        }
    }

    // Users

    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((password == null ? "" : password).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return Integer.toHexString((password == null ? "" : password).hashCode());
        }
    }

    public static synchronized boolean registerUser(String fullName, String email, String plainPassword) {
        initDatabase();
        String normEmail = email == null ? "" : email.trim().toLowerCase();
        if (normEmail.isEmpty() || plainPassword == null || plainPassword.length() < 6) {
            return false;
        }
        if (findUserByEmail(normEmail) != null) {
            return false;
        }
        String hash = hashPassword(plainPassword);
        String createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        String sql = "INSERT INTO users (full_name, email, password_hash, role, created_at) VALUES (?, ?, ?, 'PHARMACIST', ?)";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, normEmail);
            ps.setString(3, hash);
            ps.setString(4, createdAt);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("MySQL Register Error: " + e.getMessage());
            return false;
        }
    }

    public static synchronized UserRecord authenticateUser(String email, String plainPassword) {
        initDatabase();
        String normEmail = email == null ? "" : email.trim().toLowerCase();
        String expectedHash = hashPassword(plainPassword);

        String sql = "SELECT full_name, email, role FROM users WHERE LOWER(email) = ? AND password_hash = ?";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normEmail);
            ps.setString(2, expectedHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new UserRecord(rs.getString("full_name"), rs.getString("email"), rs.getString("role"));
                }
            }
        } catch (Exception e) {
            System.out.println("MySQL Login Error: " + e.getMessage());
        }
        return null;
    }

    public static synchronized UserRecord findUserByEmail(String email) {
        String normEmail = email == null ? "" : email.trim().toLowerCase();
        String sql = "SELECT full_name, email, role FROM users WHERE LOWER(email) = ?";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normEmail);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new UserRecord(rs.getString("full_name"), rs.getString("email"), rs.getString("role"));
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // Medications

    public static synchronized void saveItem(MedicalItem item) {
        initDatabase();
        String type = (item instanceof TabletMedication) ? "TABLET" : "LIQUID";
        double extra = (item instanceof TabletMedication)
                ? ((TabletMedication) item).getPillCountPerBottle()
                : ((LiquidMedication) item).getVolumeMl();

        String sql = "REPLACE INTO medications (id, name, type, stock, dosage, batch, extra) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getMedicationId());
            ps.setString(2, item.getName());
            ps.setString(3, type);
            ps.setInt(4, item.getStockQuantity());
            ps.setDouble(5, item.getDosageMg());
            ps.setString(6, item.getBatchCode());
            ps.setDouble(7, extra);
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("MySQL Save Error: " + e.getMessage());
        }
    }

    public static synchronized void deleteItem(String id) {
        initDatabase();
        String sql = "DELETE FROM medications WHERE UPPER(id) = UPPER(?)";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("MySQL Delete Error: " + e.getMessage());
        }
    }

    public static synchronized List<MedicalItem> loadAllItems() {
        initDatabase();
        List<MedicalItem> list = new ArrayList<>();
        String sql = "SELECT id, name, type, stock, dosage, batch, extra FROM medications ORDER BY id";
        try (Connection conn = getMysqlConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString("id");
                String name = rs.getString("name");
                String type = rs.getString("type");
                int stock = rs.getInt("stock");
                double dosage = rs.getDouble("dosage");
                String batch = rs.getString("batch");
                double extra = rs.getDouble("extra");
                if ("TABLET".equalsIgnoreCase(type)) {
                    list.add(new TabletMedication(id, name, stock, dosage, batch, (int) extra));
                } else {
                    list.add(new LiquidMedication(id, name, stock, dosage, batch, extra));
                }
            }
        } catch (Exception e) {
            System.out.println("MySQL Load Error: " + e.getMessage());
        }
        return list;
    }

    // Invoices

    public static synchronized void saveInvoice(Invoice inv) {
        initDatabase();
        String sql = "REPLACE INTO invoices (invoice_no, patient_name, medication_id, medication_name, quantity, unit_price, subtotal, gst_amount, total_amount, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, inv.getInvoiceNo());
            ps.setString(2, inv.getPatientName());
            ps.setString(3, inv.getMedicationId());
            ps.setString(4, inv.getMedicationName());
            ps.setInt(5, inv.getQuantity());
            ps.setDouble(6, inv.getUnitPrice());
            ps.setDouble(7, inv.getSubtotal());
            ps.setDouble(8, inv.getGstAmount());
            ps.setDouble(9, inv.getTotalAmount());
            ps.setString(10, inv.getCreatedAt());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("MySQL Invoice Save Error: " + e.getMessage());
        }
    }

    public static synchronized List<Invoice> loadAllInvoices() {
        initDatabase();
        List<Invoice> list = new ArrayList<>();
        String sql = "SELECT invoice_no, patient_name, medication_id, medication_name, quantity, unit_price, subtotal, gst_amount, total_amount, created_at FROM invoices ORDER BY created_at DESC";
        try (Connection conn = getMysqlConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Invoice(
                        rs.getString("invoice_no"), rs.getString("patient_name"),
                        rs.getString("medication_id"), rs.getString("medication_name"),
                        rs.getInt("quantity"), rs.getDouble("unit_price"),
                        rs.getDouble("subtotal"), rs.getDouble("gst_amount"),
                        rs.getDouble("total_amount"), rs.getString("created_at")));
            }
        } catch (Exception e) {
            System.out.println("MySQL Invoice Load Error: " + e.getMessage());
        }
        return list;
    }

    public static synchronized void deleteInvoice(String invoiceNo) {
        initDatabase();
        String sql = "DELETE FROM invoices WHERE invoice_no = ?";
        try (Connection conn = getMysqlConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, invoiceNo);
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("MySQL Invoice Delete Error: " + e.getMessage());
        }
    }
}
