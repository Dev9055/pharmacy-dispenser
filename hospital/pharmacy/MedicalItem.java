package hospital.pharmacy;

public abstract class MedicalItem implements Dispenseable {
    protected String medicationId;
    protected String name;
    protected int stockQuantity;
    protected double dosageMg;
    protected String batchCode;

    public static final String FACILITY_CODE = "HOSPITAL_PHARMACY_01";

    public MedicalItem(String medicationId, String name, int stockQuantity, double dosageMg, String batchCode) {
        this.medicationId = medicationId;
        this.name = name;
        this.stockQuantity = stockQuantity;
        this.dosageMg = dosageMg;
        this.batchCode = batchCode;
    }

    public abstract String getStorageType();
    public abstract double calculateRestockCost();

    public String getName() { return this.name; }
    public int getStockQuantity() { return this.stockQuantity; }
    public String getMedicationId() { return this.medicationId; }
    public String getBatchCode() { return this.batchCode; }
    public double getDosageMg() { return this.dosageMg; }

    public synchronized void restock(int quantity) {
        if (quantity > 0) {
            this.stockQuantity += quantity;
        }
    }
}
