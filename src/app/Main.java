package app;

import data.ClientRepository;
import data.ClientSummary;
import domain.Address;
import domain.AuditLog;
import domain.Client;
import domain.ClientRequest;
import domain.ClientTier;
import domain.Employee;
import domain.EmployeeRole;
import domain.Inventory;
import domain.OperationalOrder;
import domain.OrderLine;
import domain.OrderRegistrationService;
import domain.OrderStatus;
import domain.PreparationService;
import domain.Recipient;
import domain.RequestLine;
import domain.Sku;
import domain.StockMovement;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.SQLException;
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
        PreparationService preparation = new PreparationService(registration, auditLog);
        ClientRepository clientRepository = new ClientRepository();
        Employee preparationActor = args.length == 1 && "--office-preparation-demo".equals(args[0])
                ? office : warehouse;

        try (Scanner input = new Scanner(System.in)) {
            runConsole(input, office, warehouse, preparationActor, inventory, registration, preparation, auditLog,
                    clientRepository, List.of(alpha, beta), List.of(north, south), List.of(northDock, southDock),
                    List.of(keyboard, mouse));
        }
    }

    private static void runConsole(
            Scanner input, Employee office, Employee warehouse, Employee preparationActor, Inventory inventory,
            OrderRegistrationService registration, PreparationService preparation, AuditLog auditLog,
            ClientRepository clientRepository,
            List<Client> clients, List<Recipient> recipients, List<Address> addresses, List<Sku> skus) {
        System.out.println("LogiCore | I2 preparation demo");
        System.out.println("Clients: C01 Alpha, C02 Beta");
        System.out.println("Recipients: R01 North (C01), R02 South (C02)");
        System.out.println("Addresses: A01 North Dock (R01), A02 South Dock (R02)");
        System.out.println("SKUs: KB-01 Keyboard, MS-01 Mouse");

        while (true) {
            System.out.print("\nAction (1 register, 2 lookup, 3 worklist, 4 MySQL client lookup, "
                    + "5 start preparation, blank to exit): ");
            if (!input.hasNextLine()) {
                return;
            }

            String action = input.nextLine().strip();
            if (action.isEmpty()) {
                return;
            }

            try {
                if ("1".equals(action)) {
                    registerOneOrder(input, office, registration, clients, recipients, addresses, skus);
                } else if ("2".equals(action)) {
                    String orderId = readLine(input, "Order ID: ");
                    OperationalOrder order = registration.findOrderById(office, orderId);
                    if (order == null) {
                        System.out.println("No order found for " + orderId + ".");
                    } else {
                        printOrderTrace(inventory, registration, order);
                    }
                } else if ("3".equals(action)) {
                    printWarehouseWorklist(inventory, registration, warehouse);
                } else if ("4".equals(action)) {
                    readClientFromDatabase(input, clientRepository);
                } else if ("5".equals(action)) {
                    String orderId = readLine(input, "Order ID: ");
                    OperationalOrder order = preparation.start(preparationActor, orderId);
                    printOrderTrace(inventory, registration, order);
                } else {
                    System.out.println("Choose 1, 2, 3, 4, 5 or blank to exit.");
                }
            } catch (DateTimeParseException exception) {
                System.out.println("Registration rejected. Enter the date as YYYY-MM-DD.");
            } catch (NumberFormatException exception) {
                System.out.println("Registration rejected. Enter the carton quantity as a whole number.");
            } catch (IllegalArgumentException exception) {
                System.out.println("Action rejected. " + exception.getMessage());
            } catch (java.util.NoSuchElementException exception) {
                return;
            }

            System.out.printf("Requests: %d | Orders: %d | Audit entries: %d%n",
                    registration.getRequestCount(), registration.getOrderCount(),
                    auditLog.getEntries().size());
        }
    }

    private static void readClientFromDatabase(Scanner input, ClientRepository clientRepository) {
        String enteredId = readLine(input, "Database client ID: ");
        BigInteger clientId;
        try {
            clientId = new BigInteger(enteredId);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a positive whole-number client ID.");
        }
        if (clientId.signum() <= 0) {
            throw new IllegalArgumentException("Enter a positive whole-number client ID.");
        }

        try {
            ClientSummary client = clientRepository.findById(clientId);
            if (client == null) {
                System.out.println("No client found for database ID " + clientId + ".");
                return;
            }
            System.out.printf("Database client %s | %s | Tier %s%n",
                    client.getId(), client.getName(), client.getTier());
        } catch (SQLException exception) {
            System.out.println("Client lookup failed: " + exception.getMessage());
        }
    }

    private static void registerOneOrder(
            Scanner input, Employee office, OrderRegistrationService registration,
            List<Client> clients, List<Recipient> recipients, List<Address> addresses, List<Sku> skus) {
        String reference = readLine(input, "Client reference: ");
        if (reference.isEmpty()) {
            throw new IllegalArgumentException("Enter a client reference.");
        }

        Client client = select(input, "Client ID: ", clients, Client::getId);
        Recipient recipient = select(input, "Recipient ID: ", recipients, Recipient::getId);
        Address address = select(input, "Address ID: ", addresses, Address::getId);
        LocalDate orderDate = LocalDate.parse(readLine(input, "Order date (YYYY-MM-DD): "));
        List<RequestLine> lines = readLines(input, skus);

        OrderRegistrationService.RegistrationResult result = registration.register(
                office, client, reference, recipient, address, orderDate, lines);
        printRegistration(result);
    }

    private static void printOrderTrace(
            Inventory inventory, OrderRegistrationService registration, OperationalOrder order) {
        ClientRequest request = order.getRequest();
        Client owner = request.getClient();
        System.out.printf("%nOrder %s | Request %s | Owner %s %s | Status %s%n",
                order.getId(), request.getClientReference(),
                owner.getId(), owner.getName(), order.getStatus());
        System.out.printf("Recipient %s | Saved delivery address: %s%n",
                request.getRecipient().getName(), request.getSavedDeliveryAddress());

        for (OrderLine line : order.getLines()) {
            Sku sku = line.getSku();
            int available = registration.available(owner, sku);
            int shortage = order.getStatus() == OrderStatus.REGISTERED
                    ? Math.max(0, line.getCartons() - available)
                    : 0;
            int committedByOrder = order.getStatus() == OrderStatus.IN_PREPARATION
                    ? line.getCartons()
                    : 0;
            System.out.printf("SKU %s | Zone %s | Requested/cartons %d | On hand %d | Committed %d"
                            + " | Available %d | Shortage %d | Committed by this order %d%n",
                    sku.getCode(), sku.getHomeZone(), line.getCartons(),
                    inventory.onHand(owner, sku), registration.committed(owner, sku),
                    available, shortage, committedByOrder);
        }
    }

    private static void printWarehouseWorklist(
            Inventory inventory, OrderRegistrationService registration, Employee warehouse) {
        List<OperationalOrder> worklist = registration.getWarehouseWorklist(warehouse);
        if (worklist.isEmpty()) {
            System.out.println("No registered or in-preparation work.");
            return;
        }

        System.out.println("\nWarehouse worklist:");
        for (OperationalOrder order : worklist) {
            printOrderTrace(inventory, registration, order);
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
