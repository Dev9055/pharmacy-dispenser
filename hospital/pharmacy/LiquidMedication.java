package hospital.pharmacy;

public class LiquidMedication extends MedicalItem {
    private double volumeMl;

    public LiquidMedication(String id, String name, int stock, double dosage, String batch, double volume) {
        super(id, name, stock, dosage, batch);
        this.volumeMl = volume;
    }

    public double getVolumeMl() {
        return this.volumeMl;
    }

    @Override
    public String getStorageType() { return "Refrigerated Bay"; }

    @Override
    public double calculateRestockCost() { return this.stockQuantity * 45.0; }

    @Override
    public boolean verifyDosage(double requestedDose) { return this.dosageMg == requestedDose; }

    @Override
    public void dispenseUnit() {
        if (this.stockQuantity > 0) {
            this.stockQuantity--;
            System.out.println("Dispensed 1 vial of liquid: " + this.name);
        } else {
            System.out.println("Error: Out of stock for " + this.name);
        }
    }
}
