package app;

import data.EmployeeAccountRepository;
import domain.EmployeeRole;

import java.io.Console;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;

public final class F5DemoMain {
    public static void main(String[] args) {
        if (args.length != 1 || !isCommand(args[0])) {
            System.out.println("Usage: app.F5DemoMain <bootstrap|sign-in|add-demo-account|add-demo-client>");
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

    private static boolean isCommand(String command) {
        return "bootstrap".equals(command) || "sign-in".equals(command)
                || "add-demo-account".equals(command) || "add-demo-client".equals(command);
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
        String roleName = readLine(console, "Demo employee role (OFFICE or WAREHOUSE): ");
        EmployeeRole role = switch (roleName.strip().toUpperCase(Locale.ROOT)) {
            case "OFFICE" -> EmployeeRole.OFFICE;
            case "WAREHOUSE" -> EmployeeRole.WAREHOUSE;
            default -> throw new IllegalArgumentException("Choose OFFICE or WAREHOUSE for the demo account.");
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
