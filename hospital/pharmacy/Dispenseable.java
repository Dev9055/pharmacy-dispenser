package hospital.pharmacy;

public interface Dispenseable {
    boolean verifyDosage(double requestedDose);
    void dispenseUnit();
}
