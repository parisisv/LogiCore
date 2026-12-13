package app;

import domain.Address;
import domain.AuditLog;
import domain.Client;
import domain.ClientTier;
import domain.Employee;
import domain.EmployeeRole;
import domain.Inventory;
import domain.OperationalOrder;
import domain.OrderLine;
import domain.OrderRegistrationService;
import domain.Recipient;
import domain.RequestLine;
import domain.Sku;
import domain.StockMovement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public final class Main {
    public static void main(String[] args) {
        Address northDock = new Address("A01", "10 Industrial Road, North Dock");
        Address southDock = new Address("A02", "20 Warehouse Road, South Dock");

        Recipient north = new Recipient("R01", "North Distribution", List.of(northDock));
        Recipient south = new Recipient("R02", "South Distribution", List.of(southDock));

        Client alpha = new Client("C01", "Alpha", ClientTier.STANDARD, List.of(north));
        Client beta = new Client("C02", "Beta", ClientTier.PREMIUM, List.of(south));

        Sku keyboard = new Sku("KB-01", "Z01", true, new BigDecimal("5.55"));
        Sku mouse = new Sku("MS-01", "Z02", true, new BigDecimal("4.20"));

        Employee office = new Employee("E01", EmployeeRole.OFFICE, true);
        Employee warehouse = new Employee("E02", EmployeeRole.WAREHOUSE, true);

        // These IN movements represent receipts confirmed before the demonstration.
        LocalDateTime receiptTime = LocalDate.now().minusDays(1).atTime(9, 0);
        Inventory inventory = new Inventory(List.of(
                new StockMovement(alpha, keyboard, 8, "REC-001", receiptTime, warehouse),
                new StockMovement(alpha, mouse, 3, "REC-001", receiptTime, warehouse),
                new StockMovement(beta, keyboard, 12, "REC-002", receiptTime, warehouse)));

        AuditLog auditLog = new AuditLog();
        OrderRegistrationService registration = new OrderRegistrationService(inventory, auditLog);

        try (Scanner input = new Scanner(System.in)) {
            runConsole(input, office, registration, auditLog,
                    List.of(alpha, beta), List.of(north, south), List.of(northDock, southDock),
                    List.of(keyboard, mouse));
        }
    }

    private static void runConsole(
            Scanner input, Employee office, OrderRegistrationService registration, AuditLog auditLog,
            List<Client> clients, List<Recipient> recipients, List<Address> addresses, List<Sku> skus) {
        System.out.println("LogiCore | Increment 1");
        System.out.println("Clients: C01 Alpha, C02 Beta");
        System.out.println("Recipients: R01 North (C01), R02 South (C02)");
        System.out.println("Addresses: A01 North Dock (R01), A02 South Dock (R02)");
        System.out.println("SKUs: KB-01 Keyboard, MS-01 Mouse");

        while (true) {
            System.out.print("\nClient reference (blank to exit): ");
            if (!input.hasNextLine()) {
                return;
            }

            String reference = input.nextLine().strip();
            if (reference.isEmpty()) {
                return;
            }

            try {
                Client client = select(input, "Client ID: ", clients, Client::getId);
                Recipient recipient = select(input, "Recipient ID: ", recipients, Recipient::getId);
                Address address = select(input, "Address ID: ", addresses, Address::getId);
                LocalDate orderDate = LocalDate.parse(readLine(input, "Order date (YYYY-MM-DD): "));
                List<RequestLine> lines = readLines(input, skus);

                OrderRegistrationService.RegistrationResult result = registration.register(
                        office, client, reference, recipient, address, orderDate, lines);
                printRegistration(result);
            } catch (DateTimeParseException exception) {
                System.out.println("Registration rejected. Enter the date as YYYY-MM-DD.");
            } catch (NumberFormatException exception) {
                System.out.println("Registration rejected. Enter the carton quantity as a whole number.");
            } catch (IllegalArgumentException exception) {
                System.out.println("Registration rejected. " + exception.getMessage());
            } catch (java.util.NoSuchElementException exception) {
                return;
            }

            System.out.printf("Requests: %d | Orders: %d | Audit entries: %d%n",
                    registration.getRequestCount(), registration.getOrderCount(),
                    auditLog.getEntries().size());
        }
    }

    private static List<RequestLine> readLines(Scanner input, List<Sku> skus) {
        List<RequestLine> lines = new ArrayList<>();
        while (true) {
            String skuCode = readLine(input, "SKU code (blank to finish): ");
            if (skuCode.isEmpty()) {
                return lines;
            }

            Sku sku = findById(skus, skuCode, Sku::getCode);
            int cartons = Integer.parseInt(readLine(input, "Cartons: "));
            lines.add(new RequestLine(sku, cartons));
        }
    }

    private static void printRegistration(OrderRegistrationService.RegistrationResult result) {
        OperationalOrder order = result.getOrder();
        System.out.printf("%nOrder %s | Client reference %s | %s%n",
                order.getId(), order.getRequest().getClientReference(), order.getStatus());
        System.out.println("Saved delivery address: " + order.getRequest().getSavedDeliveryAddress());

        for (OrderLine line : order.getLines()) {
            String sku = line.getSku().getCode();
            int available = result.getAvailableCartons(sku);
            int shortage = Math.max(0, line.getCartons() - available);
            System.out.printf("%s | Requested: %d | Available: %d | Shortage: %d | Committed by this order: 0%n",
                    sku, line.getCartons(), available, shortage);
        }
    }

    private static String readLine(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.nextLine().strip();
    }

    private static <T> T select(Scanner input, String prompt, List<T> choices,
            java.util.function.Function<T, String> getId) {
        return findById(choices, readLine(input, prompt), getId);
    }

    private static <T> T findById(List<T> choices, String id,
            java.util.function.Function<T, String> getId) {
        for (T choice : choices) {
            if (getId.apply(choice).equals(id)) {
                return choice;
            }
        }
        throw new IllegalArgumentException("Unknown ID: " + id);
    }
}
