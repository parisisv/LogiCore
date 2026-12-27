package app;

import data.AuditService;
import data.ClientRepository;
import data.ConnectionFactory;
import data.EmployeeAccountRepository;
import domain.EmployeeRole;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.SQLException;

public final class F5SetupService {
    private final EmployeeAccountRepository accounts;
    private final AuthService auth;
    private final AuditService audit = new AuditService();
    private final ClientRepository clients = new ClientRepository();

    public F5SetupService(EmployeeAccountRepository accounts, AuthService auth) {
        this.accounts = accounts;
        this.auth = auth;
    }

    public BigInteger bootstrapAdmin(String username, String employeeName, char[] password) throws SQLException {
        String login = requiredText(username, "Username", 80);
        String name = requiredText(employeeName, "Employee name", 160);
        String passwordHash = AuthService.hashPassword(password);

        // Serialize the empty-table check with any competing bootstrap insert.
        return inTransaction(Connection.TRANSACTION_SERIALIZABLE, connection -> {
            if (accounts.hasAccounts(connection)) {
                throw new IllegalArgumentException("Initial Admin setup requires an empty employee table.");
            }
            BigInteger adminId = accounts.insert(connection, login, name, passwordHash, EmployeeRole.ADMIN);
            audit.record(connection, adminId, "BOOTSTRAP_ADMIN", "EmployeeAccount", adminId,
                    "Provisioned the first Admin account.", adminId);
            return adminId;
        });
    }

    public BigInteger addDemoAccount(AuthService.Session session, String username, String employeeName,
            char[] password, EmployeeRole role) throws SQLException {
        if (role != EmployeeRole.OFFICE && role != EmployeeRole.WAREHOUSE && role != EmployeeRole.MANAGER) {
            throw new IllegalArgumentException("Choose OFFICE, WAREHOUSE or MANAGER for the demo account.");
        }
        String login = requiredText(username, "Username", 80);
        String name = requiredText(employeeName, "Employee name", 160);
        String passwordHash = AuthService.hashPassword(password);

        return inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.ADMIN);
            BigInteger employeeId = accounts.insert(connection, login, name, passwordHash, role);
            audit.record(connection, session.employeeId(), "CREATE_DEMO_ACCOUNT", "EmployeeAccount", employeeId,
                    "Provisioned a demo " + role + " account.", employeeId);
            return employeeId;
        });
    }

    public BigInteger addDemoClient(AuthService.Session session, String clientName) throws SQLException {
        String name = requiredText(clientName, "Client name", 180);
        return inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            BigInteger clientId = clients.insertDemoClient(connection, name);
            audit.record(connection, session.employeeId(), "CREATE_DEMO_CLIENT", "Client", clientId,
                    "Created a demo client with the default pricing tier.", null);
            return clientId;
        });
    }

    static <T> T inTransaction(int isolation, SetupWork<T> work) throws SQLException {
        try (Connection connection = ConnectionFactory.open()) {
            connection.setTransactionIsolation(isolation);
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
    }

    private static String requiredText(String value, String label, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        String trimmed = value.strip();
        if (trimmed.codePointCount(0, trimmed.length()) > maxLength) {
            throw new IllegalArgumentException(label + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    @FunctionalInterface
    interface SetupWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
