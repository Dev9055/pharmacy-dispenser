package hospital.pharmacy;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Invoice
public class Invoice {
    private final String invoiceNo;
    private final String patientName;
    private final String medicationId;
    private final String medicationName;
    private final int quantity;
    private final double unitPrice;
    private final double subtotal;
    private final double gstAmount;
    private final double totalAmount;
    private final String createdAt;

    public Invoice(String invoiceNo, String patientName, String medicationId, String medicationName,
                   int quantity, double unitPrice, double subtotal, double gstAmount, double totalAmount, String createdAt) {
        this.invoiceNo = invoiceNo;
        this.patientName = patientName;
        this.medicationId = medicationId;
        this.medicationName = medicationName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
        this.gstAmount = gstAmount;
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
    }

    public static Invoice create(MedicalItem item, int quantity, String patientName) {
        LocalDateTime now = LocalDateTime.now();
        String datePart = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String timePart = now.format(DateTimeFormatter.ofPattern("HHmmss"));
        String invNo = "INV-" + datePart + "-" + timePart;
        String timestamp = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        String cleanPatient = (patientName == null || patientName.isBlank()) ? "Walk-in Patient" : patientName.trim();
        double unitPrice = (item instanceof TabletMedication) ? 15.0 : 60.0;
        double subtotal = round2(unitPrice * quantity);
        double gstAmount = round2(subtotal * 0.12); // 12% GST
        double totalAmount = round2(subtotal + gstAmount);

        return new Invoice(invNo, cleanPatient, item.getMedicationId(), item.getName(),
                quantity, unitPrice, subtotal, gstAmount, totalAmount, timestamp);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public String getInvoiceNo() { return invoiceNo; }
    public String getPatientName() { return patientName; }
    public String getMedicationId() { return medicationId; }
    public String getMedicationName() { return medicationName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getSubtotal() { return subtotal; }
    public double getGstAmount() { return gstAmount; }
    public double getTotalAmount() { return totalAmount; }
    public String getCreatedAt() { return createdAt; }

    public String toJson() {
        return String.format(
                "{\"invoiceNo\":\"%s\",\"patientName\":\"%s\",\"medicationId\":\"%s\",\"medicationName\":\"%s\",\"quantity\":%d,\"unitPrice\":%.2f,\"subtotal\":%.2f,\"gstAmount\":%.2f,\"totalAmount\":%.2f,\"createdAt\":\"%s\"}",
                esc(invoiceNo), esc(patientName), esc(medicationId), esc(medicationName),
                quantity, unitPrice, subtotal, gstAmount, totalAmount, esc(createdAt));
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
