package hospital.pharmacy;

import java.net.BindException;
import java.util.Scanner;

public class DispenserApp {
    public static void main(String[] args) {
        PharmacyInventory inventory = new PharmacyInventory(10);
        inventory.loadFromDatabaseOrSeed();

        int startPort = 8080;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                startPort = Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        // Start server
        PharmacyWebServer activeServer = null;
        for (int p = startPort; p < startPort + 10; p++) {
            try {
                PharmacyWebServer webServer = new PharmacyWebServer(inventory, p);
                webServer.start();
                activeServer = webServer;
                break;
            } catch (BindException busy) {
                System.out.println("Port " + p + " is already in use, trying port " + (p + 1) + "...");
            } catch (Exception e) {
                System.out.println("Web server error on port " + p + ": " + e.getMessage());
                break;
            }
        }

        if (activeServer != null) {
            System.out.println("=======================================================");
            System.out.println(" Web UI is running at: http://localhost:" + activeServer.getPort());
            System.out.println(" Database Engine:      " + PharmacyDatabase.getActiveEngineLabel());
            System.out.println(" Demo Login:           admin@pharmacy.com / Admin@123");
            System.out.println("=======================================================");
        }

        if (args.length > 0 && "--web-only".equalsIgnoreCase(args[0])) {
            try {
                Thread.currentThread().join();
            } catch (InterruptedException ignored) {
            }
            return;
        }

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        do {
            System.out.println("\n=======================================");
            System.out.println(" AUTOMATED PHARMACY DISPENSER SYSTEM");
            System.out.println("=======================================");
            System.out.println("1. View Full Inventory");
            System.out.println("2. Dispense Medication");
            System.out.println("3. Verify Prescription Dosage");
            System.out.println("4. Check Low-Stock Alerts");
            System.out.println("5. Estimate Total Restock Cost");
            System.out.println("6. Add New Medication");
            System.out.println("7. Restock Medication");
            System.out.println("8. Delete Medication");
            System.out.println("9. Exit System");
            System.out.print("Select an option (1-9): ");

            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;

            int choice;
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid option. Please enter a number between 1 and 9.");
                continue;
            }

            try {
                switch (choice) {
                    case 1:
                        inventory.displayInventory();
                        break;

                    case 2:
                        inventory.displayInventory();
                        System.out.print("Enter Medication ID to dispense: ");
                        String id = scanner.nextLine();
                        MedicalItem item = inventory.findById(id);

                        if (item != null) {
                            System.out.print("Choose dispatch type - (1) Single Unit or (2) Bulk Quantity: ");
                            int dispenseType = Integer.parseInt(scanner.nextLine().trim());

                            if (dispenseType == 1) {
                                item.dispenseUnit();
                            } else if (dispenseType == 2) {
                                if (item instanceof TabletMedication) {
                                    System.out.print("Enter quantity to dispense: ");
                                    int qty = Integer.parseInt(scanner.nextLine().trim());
                                    ((TabletMedication) item).dispenseUnit(qty);
                                } else {
                                    System.out.println("Bulk dispatch is only supported for tablets. Dispensing 1 unit instead.");
                                    item.dispenseUnit();
                                }
                            } else {
                                System.out.println("Invalid dispatch type selected.");
                            }
                            inventory.saveUpdatedItem(item);
                        } else {
                            System.out.println("Error: Medication ID not found.");
                        }
                        break;

                    case 3:
                        inventory.displayInventory();
                        System.out.print("Enter Medication ID to verify: ");
                        String verifyId = scanner.nextLine();
                        MedicalItem verifyItem = inventory.findById(verifyId);
                        if (verifyItem != null) {
                            System.out.print("Enter requested dosage strength in mg: ");
                            double dose = Double.parseDouble(scanner.nextLine().trim());
                            if (verifyItem.verifyDosage(dose)) {
                                System.out.println("SUCCESS: Dosage matches standard prescription requirements.");
                            } else {
                                System.out.println("SAFETY ALERT: Dosage mismatch.");
                            }
                        } else {
                            System.out.println("Error: Medication ID not found.");
                        }
                        break;

                    case 4:
                        System.out.print("Enter safety stock threshold limit: ");
                        int threshold = Integer.parseInt(scanner.nextLine().trim());
                        inventory.checkLowStockAlerts(threshold);
                        break;

                    case 5:
                        inventory.calculateTotalRestockBudget();
                        break;

                    case 6:
                        inventory.displayInventory();
                        inventory.addNewItem(scanner);
                        break;

                    case 7:
                        inventory.displayInventory();
                        System.out.print("Enter Medication ID to restock: ");
                        String restockId = scanner.nextLine();
                        MedicalItem restockItem = inventory.findById(restockId);
                        if (restockItem != null) {
                            System.out.print("Enter quantity to add: ");
                            int addQty = Integer.parseInt(scanner.nextLine().trim());
                            restockItem.restock(addQty);
                            inventory.saveUpdatedItem(restockItem);
                            System.out.println("SUCCESS: Restocked " + restockItem.getName() + " (New stock: " + restockItem.getStockQuantity() + ")");
                        } else {
                            System.out.println("Error: Medication ID not found.");
                        }
                        break;

                    case 8:
                        inventory.displayInventory();
                        System.out.print("Enter Medication ID to delete: ");
                        String deleteId = scanner.nextLine();
                        if (inventory.deleteItem(deleteId)) {
                            System.out.println("SUCCESS: Medication removed from inventory.");
                        } else {
                            System.out.println("Error: Medication ID not found.");
                        }
                        break;

                    case 9:
                        running = false;
                        System.out.println("Shutting down dispenser system. Safe trip!");
                        System.exit(0);
                        break;

                    default:
                        System.out.println("Invalid option. Please choose between 1 and 9.");
                }
            } catch (Exception e) {
                System.out.println("Input error: " + e.getMessage());
            }
        } while (running);

        scanner.close();
    }
}
