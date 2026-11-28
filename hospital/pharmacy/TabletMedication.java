package hospital.pharmacy;

public class TabletMedication extends MedicalItem {
    private int pillCountPerBottle;

    public TabletMedication(String id, String name, int stock, double dosage, String batch, int count) {
        super(id, name, stock, dosage, batch);
        this.pillCountPerBottle = count;
    }

    public int getPillCountPerBottle() {
        return this.pillCountPerBottle;
    }

    @Override
    public String getStorageType() { return "Room Temperature Shelf"; }

    @Override
    public double calculateRestockCost() { return this.stockQuantity * 10.0; }

    @Override
    public boolean verifyDosage(double requestedDose) { return this.dosageMg == requestedDose; }

    @Override
    public void dispenseUnit() {
        if (this.stockQuantity > 0) {
            this.stockQuantity--;
            System.out.println("Dispensed 1 bottle of tablet: " + this.name);
        } else {
            System.out.println("Error: Out of stock for " + this.name);
        }
    }

    public void dispenseUnit(int count) {
        if (this.stockQuantity >= count) {
            this.stockQuantity -= count;
            System.out.println("Dispensed " + count + " bottles of tablet: " + this.name);
        } else {
            System.out.println("Error: Insufficient stock for bulk request of " + this.name);
        }
    }
}
