package app;

import data.ClientSummary;
import data.EmployeeAccountRepository;
import data.ReceivingRepository.Delivery;
import data.ReceivingRepository.Item;
import data.ReferenceQueries.CatalogueItem;
import data.ReferenceQueries.Partner;
import domain.ReceivingLines.Line;

import java.io.Console;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class R2DemoMain {
    public static void main(String[] args) {
        if (args.length != 1 || !List.of("expect", "pending", "show", "confirm").contains(args[0])) {
            System.out.println("Usage: app.R2DemoMain <expect|pending|show|confirm>");
            return;
        }
        Console console = System.console();
        if (console == null) {
            System.err.println("Run receiving in an interactive terminal to sign in.");
            System.exit(1);
            return;
        }
        AuthService auth = new AuthService(new EmployeeAccountRepository());
        ReceivingService receiving = new ReceivingService(auth);
        try {
            AuthService.Session session = F5DemoMain.signIn(console, auth);
            switch (args[0]) {
                case "expect" -> expect(console, receiving, session);
                case "pending" -> {
                    List<Delivery> deliveries = receiving.pending(session);
                    if (deliveries.isEmpty()) {
                        console.printf("No pending deliveries.%n");
                    }
                    for (Delivery delivery : deliveries) {
                        printDelivery(console, delivery);
                    }
                }
                case "show", "confirm" -> {
                    BigInteger id = F5DemoMain.readId(console, "Expected delivery ID: ");
                    ReceivingService.Detail detail = receiving.detail(session, id);
                    printDetail(console, detail);
                    if ("confirm".equals(args[0])) {
                        if (detail.delivery().receiptReference() != null) {
                            throw new IllegalArgumentException("This delivery has already been received.");
                        }
                        String reference = F5DemoMain.readLine(console, "Supplier delivery reference: ");
                        printDetail(console, receiving.confirmReceipt(session, id, reference, readLines(console)));
                    }
                }
            }
        } catch (IllegalArgumentException ex) {
            System.err.println(ex.getMessage());
            System.exit(1);
        } catch (SQLException ex) {
            if ("Audit entry could not be saved.".equals(ex.getMessage())) {
                System.err.println("Receipt or expectation audit failed. Check the delivery before retrying.");
            } else {
                System.err.printf("Receiving database operation failed (SQL state %s). Check the delivery before retrying.%n",
                        ex.getSQLState());
            }
            System.exit(1);
        }
    }

    private static void expect(Console console, ReceivingService receiving,
            AuthService.Session session) throws SQLException {
        for (ClientSummary client : receiving.clients(session)) {
            console.printf("Client %s | %s%n", client.getId(), client.getName());
        }
        BigInteger client = F5DemoMain.readId(console, "Client ID: ");
        ReceivingService.ExpectationChoices rows = receiving.expectationChoices(session, client);
        for (Partner supplier : rows.suppliers()) {
            console.printf("Supplier %s | %s%n", supplier.id(), supplier.name());
        }
        BigInteger supplier = F5DemoMain.readId(console, "Linked supplier ID: ");
        String note = F5DemoMain.readLine(console, "Client authorization: ");
        for (CatalogueItem item : rows.catalogue()) {
            console.printf("SKU %s | %s | Zone %s%n", item.skuId(), item.code(), item.zoneCode());
        }
        BigInteger delivery = receiving.expect(session, client, supplier, note, readLines(console));
        console.printf("Registered expected delivery %s. Stock unchanged.%n", delivery);
    }

    private static List<Line> readLines(Console console) {
        List<Line> lines = new ArrayList<>();
        String sku = F5DemoMain.readLine(console, "SKU ID (blank to finish): ").strip();
        while (!sku.isEmpty()) {
            String cartons = F5DemoMain.readLine(console, "Cartons: ").strip();
            try {
                lines.add(new Line(new BigInteger(sku), Long.parseLong(cartons)));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Enter numeric SKU IDs and whole cartons.");
            }
            sku = F5DemoMain.readLine(console, "SKU ID (blank to finish): ").strip();
        }
        return lines;
    }

    private static void printDelivery(Console console, Delivery delivery) {
        console.printf("Delivery %s | Client %s %s | Supplier %s %s%n", delivery.id(), delivery.clientId(),
                delivery.clientName(), delivery.supplierId(), delivery.supplierName());
    }

    private static void printDetail(Console console, ReceivingService.Detail detail) {
        Delivery delivery = detail.delivery();
        printDelivery(console, delivery);
        console.printf("Authorization: %s | %s%n", delivery.authorization(),
                delivery.receiptReference() == null ? "Pending" : "Received under " + delivery.receiptReference());
        for (Item item : detail.items()) {
            console.printf("SKU %s %s | Zone %s | Expected %d | Accepted %s%n", item.skuId(),
                    item.code(), item.zoneCode(), item.expected(), item.accepted() == null ? "pending" : item.accepted());
        }
    }
}
