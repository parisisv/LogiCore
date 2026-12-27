package app;

import data.ClientSummary;
import data.EmployeeAccountRepository;
import data.ReferenceQueries.CatalogueItem;
import data.ReferenceQueries.DeliveryAddress;
import data.ReferenceQueries.Partner;
import data.ReferenceQueries.Vehicle;
import domain.EmployeeRole;

import java.io.Console;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class F5DemoMain {
    private static final List<String> COMMANDS = List.of("bootstrap", "sign-in", "add-demo-account",
            "add-demo-client", "seed-partners", "seed-catalogue", "show-references", "check-key");

    public static void main(String[] args) {
        if (args.length != 1 || !COMMANDS.contains(args[0])) {
            System.out.println("Usage: app.F5DemoMain <" + String.join("|", COMMANDS) + ">");
            return;
        }

        Console console = System.console();
        if (console == null) {
            System.err.println("Run this demo in an interactive terminal to enter passwords privately.");
            System.exit(1);
            return;
        }

        EmployeeAccountRepository accounts = new EmployeeAccountRepository();
        AuthService auth = new AuthService(accounts);
        F5SetupService setup = new F5SetupService(accounts, auth);
        R1DemoService references = new R1DemoService(auth);
        try {
            if ("bootstrap".equals(args[0])) {
                bootstrap(console, setup);
                return;
            }

            AuthService.Session session = signIn(console, auth);
            console.printf("Signed in as %s (%s).%n", session.employeeName(), session.role());
            switch (args[0]) {
                case "add-demo-account" -> addDemoAccount(console, setup, session);
                case "add-demo-client" -> {
                    String name = readLine(console, "Demo client name: ");
                    BigInteger id = setup.addDemoClient(session, name);
                    console.printf("Created demo client %s with its audit entry.%n", id);
                }
                case "seed-partners" -> {
                    R1DemoService.Owners owners = references.seedPartners(session);
                    console.printf("Saved partners and addresses. Alpha ID %s, Beta ID %s.%n",
                            owners.alphaId(), owners.betaId());
                }
                case "seed-catalogue" -> {
                    R1DemoService.CatalogueIds ids = references.seedCatalogue(session);
                    console.printf("Saved Z01 ID %s, KB-01 ID %s, T01 ID %s.%n",
                            ids.zoneId(), ids.skuId(), ids.vehicleId());
                }
                case "show-references" -> showReferences(console, references, session);
                case "check-key" -> {
                    BigInteger clientId = readId(console, "Client ID: ");
                    BigInteger skuId = readId(console, "SKU ID: ");
                    references.checkKey(session, clientId, skuId);
                    console.printf("One key for client %s and SKU %s after two calls. Check rolled back.%n",
                            clientId, skuId);
                }
                default -> { } // Sign-in by itself has no further action.
            }
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            System.exit(1);
        } catch (SQLException exception) {
            if (isAuditFailure(exception)) {
                System.err.println("Audit write failed. The business change was rolled back.");
            } else {
                System.err.printf("Database operation failed (SQL state %s).%n", exception.getSQLState());
            }
            System.exit(1);
        }
    }

    private static boolean isAuditFailure(SQLException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && "Audit entry could not be saved.".equals(sqlException.getMessage())) {
                return true;
            }
        }
        return false;
    }

    private static void showReferences(Console console, R1DemoService service, AuthService.Session session)
            throws SQLException {
        List<ClientSummary> clients = service.clients(session);
        if (clients.isEmpty()) {
            console.printf("No clients available.%n");
            return;
        }
        for (ClientSummary client : clients) {
            console.printf("Client %s | %s | %s%n", client.getId(), client.getName(), client.getTier());
        }
        BigInteger id = readId(console, "Client ID: ");
        R1DemoService.References rows = service.references(session, id);
        console.printf("%s | %s | %s%n", id, rows.client().getName(), rows.client().getTier());
        for (Partner supplier : rows.suppliers()) {
            console.printf("Supplier %s | %s%n", supplier.id(), supplier.name());
        }
        for (R1DemoService.Destination destination : rows.destinations()) {
            Partner recipient = destination.recipient();
            console.printf("Recipient %s | %s%n", recipient.id(), recipient.name());
            for (DeliveryAddress address : destination.addresses()) {
                console.printf("  Address %s | %s | %s%n", address.id(), address.label(), address.text());
            }
        }
        for (CatalogueItem item : rows.catalogue()) {
            console.printf("SKU %s | %s | %s %s | %s | %s | Zone %s %s%n",
                    item.skuId(), item.code(), item.description(), item.variant(), item.pack(),
                    item.active() ? "Active" : "Inactive", item.zoneCode(), item.zoneName());
            if (item.standardRateEur() == null) {
                console.printf("  Missing STANDARD rate for %s%n", item.code());
            } else {
                console.printf("  STANDARD EUR %s | PREMIUM EUR %s%n",
                        item.standardRateEur(), item.premiumRateEur());
            }
            console.printf("  On hand %d | Committed %d | Available %d%n",
                    item.onHand(), item.committed(), item.available());
        }
        for (Vehicle vehicle : rows.vehicles()) {
            console.printf("Vehicle %s | %s | %s | %d positions | %s kg%n",
                    vehicle.id(), vehicle.code(), vehicle.type(), vehicle.positions(), vehicle.payloadKg());
        }
    }

    private static BigInteger readId(Console console, String prompt) {
        String input = readLine(console, prompt).strip();
        if (!input.matches("[0-9]{1,20}")) {
            throw new IllegalArgumentException("Enter a positive numeric database ID.");
        }
        BigInteger id = new BigInteger(input);
        if (id.signum() == 0 || id.bitLength() > 64) {
            throw new IllegalArgumentException("ID is outside the database range.");
        }
        return id;
    }

    private static void bootstrap(Console console, F5SetupService setup) throws SQLException {
        String username = readLine(console, "Initial Admin username: ");
        String name = readLine(console, "Initial Admin employee name: ");
        char[] password = readPassword(console, "Initial Admin password: ");
        try {
            BigInteger id = setup.bootstrapAdmin(username, name, password);
            console.printf("Created initial Admin %s with its audit entry.%n", id);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static AuthService.Session signIn(Console console, AuthService auth) throws SQLException {
        String username = readLine(console, "Username: ");
        char[] password = readPassword(console, "Password: ");
        try {
            return auth.signIn(username, password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static void addDemoAccount(Console console, F5SetupService setup, AuthService.Session session)
            throws SQLException {
        String username = readLine(console, "Demo employee username: ");
        String name = readLine(console, "Demo employee name: ");
        String roleName = readLine(console, "Demo employee role (OFFICE, WAREHOUSE or MANAGER): ");
        EmployeeRole role = switch (roleName.strip().toUpperCase(Locale.ROOT)) {
            case "OFFICE" -> EmployeeRole.OFFICE;
            case "WAREHOUSE" -> EmployeeRole.WAREHOUSE;
            case "MANAGER" -> EmployeeRole.MANAGER;
            default -> throw new IllegalArgumentException("Choose OFFICE, WAREHOUSE or MANAGER for the demo account.");
        };
        char[] password = readPassword(console, "Demo employee password: ");
        try {
            BigInteger id = setup.addDemoAccount(session, username, name, password, role);
            console.printf("Created demo employee %s with its audit entry.%n", id);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static String readLine(Console console, String prompt) {
        String value = console.readLine("%s", prompt);
        if (value == null) {
            throw new IllegalArgumentException("Input ended.");
        }
        return value;
    }

    private static char[] readPassword(Console console, String prompt) {
        char[] value = console.readPassword("%s", prompt);
        if (value == null) {
            throw new IllegalArgumentException("Input ended.");
        }
        return value;
    }
}
