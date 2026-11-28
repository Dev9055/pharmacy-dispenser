package hospital.pharmacy;

import javaml.regression.LinearRegression;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class PharmacyInventory {
    private final List<MedicalItem> items;
    private final LinearRegression aiModel;

    public PharmacyInventory(int capacity) {
        this.items = new ArrayList<>(capacity);
        PharmacyDatabase.initDatabase();

        // Demand model
        this.aiModel = new LinearRegression(0.000001, 500);
        double[][] trainX = {{100.0}, {200.0}, {250.0}, {500.0}, {650.0}};
        double[] trainY = {15.0, 22.0, 25.0, 40.0, 48.0};
        this.aiModel.fit(trainX, trainY);
    }

    public synchronized void loadFromDatabaseOrSeed() {
        List<MedicalItem> saved = PharmacyDatabase.loadAllItems();
        if (!saved.isEmpty()) {
            this.items.clear();
            this.items.addAll(saved);
        } else {
            add(new TabletMedication("M001", "Paracetamol", 15, 500.0, "BATCH-A99", 20));
            add(new TabletMedication("M002", "Ibuprofen", 45, 200.0, "BATCH-B12", 30));
            add(new LiquidMedication("M003", "Amoxicillin Syrup", 8, 250.0, "BATCH-C45", 100.0));
        }
    }

    public synchronized void add(MedicalItem item) {
        if (findById(item.getMedicationId()) == null) {
            this.items.add(item);
            PharmacyDatabase.saveItem(item);
        }
    }

    public synchronized List<MedicalItem> getItems() {
        return new ArrayList<>(this.items);
    }

    public synchronized int predictWeeklyDemand(MedicalItem item) {
        double[][] input = {{item.getDosageMg()}};
        double predicted = aiModel.predict(input)[0];
        return Math.max(10, (int) Math.round(predicted));
    }

    public synchronized void displayInventory() {
        System.out.println("\n--- Pharmacy Inventory (MySQL DBMS) ---");
        if (this.items.isEmpty()) {
            System.out.println("Inventory is currently empty.");
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            MedicalItem item = this.items.get(i);
            System.out.println((i + 1) + ". ID: " + item.getMedicationId() +
                               " | Name: " + item.getName() +
                               " | Stock: " + item.getStockQuantity() +
                               " | Dosage: " + item.dosageMg + "mg" +
                               " | Batch: " + item.getBatchCode() +
                               " | Storage: " + item.getStorageType() +
                               " | JLearn AI Weekly Demand: " + predictWeeklyDemand(item));
        }
    }

    public synchronized MedicalItem findById(String id) {
        if (id == null) return null;
        for (MedicalItem item : this.items) {
            if (item.getMedicationId().equalsIgnoreCase(id.trim())) {
                return item;
            }
        }
        return null;
    }

    public synchronized void saveUpdatedItem(MedicalItem item) {
        PharmacyDatabase.saveItem(item);
    }

    public synchronized boolean deleteItem(String id) {
        MedicalItem item = findById(id);
        if (item == null) {
            return false;
        }
        this.items.remove(item);
        PharmacyDatabase.deleteItem(id);
        return true;
    }

    public synchronized void checkLowStockAlerts(int threshold) {
        System.out.println("\n--- Low Stock Safety Alerts ---");
        boolean alertFound = false;
        for (MedicalItem item : this.items) {
            if (item.getStockQuantity() < threshold) {
                System.out.println("WARNING: " + item.getName() + " (ID: " + item.getMedicationId() +
                                   ") is running low! Current stock: " + item.getStockQuantity());
                alertFound = true;
            }
        }
        if (!alertFound) {
            System.out.println("All inventory items are above safety thresholds.");
        }
    }

    public synchronized double getTotalRestockCost() {
        double totalCost = 0.0;
        for (MedicalItem item : this.items) {
            totalCost += item.calculateRestockCost();
        }
        return totalCost;
    }

    public synchronized void calculateTotalRestockBudget() {
        System.out.println("\nEstimated Total Restock Cost: Rs. " + getTotalRestockCost());
    }

    public synchronized boolean addNewItem(Scanner scanner) {
        try {
            System.out.print("Enter Medication ID (e.g., M004): ");
            String id = scanner.nextLine().trim();

            if (findById(id) != null) {
                System.out.println("Error: ID already exists.");
                return false;
            }

            System.out.print("Enter Medication Name: ");
            String name = scanner.nextLine().trim();

            System.out.print("Enter Initial Stock (numbers only, e.g., 20): ");
            int stock = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter Dosage in mg (numbers only, e.g., 500): ");
            double dosage = Double.parseDouble(scanner.nextLine().trim());

            System.out.print("Enter Batch Code (e.g., BATCH-D77): ");
            String batch = scanner.nextLine().trim();

            System.out.print("Select Type (1 for Tablet, 2 for Liquid): ");
            int type = Integer.parseInt(scanner.nextLine().trim());

            if (type == 1) {
                System.out.print("Enter Pill Count Per Bottle (numbers only): ");
                int pills = Integer.parseInt(scanner.nextLine().trim());
                add(new TabletMedication(id, name, stock, dosage, batch, pills));
                System.out.println("Success: Tablet added and saved to MySQL database.");
                return true;
            } else if (type == 2) {
                System.out.print("Enter Liquid Volume in ml (numbers only, e.g., 100): ");
                double vol = Double.parseDouble(scanner.nextLine().trim());
                add(new LiquidMedication(id, name, stock, dosage, batch, vol));
                System.out.println("Success: Liquid added and saved to MySQL database.");
                return true;
            } else {
                System.out.println("Invalid type selected.");
                return false;
            }
        } catch (Exception e) {
            System.out.println("Invalid input: " + e.getMessage());
            return false;
        }
    }
}
