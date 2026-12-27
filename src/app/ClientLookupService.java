package app;

import data.ClientRepository;
import data.ClientSummary;
import data.ConnectionFactory;
import domain.EmployeeRole;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.SQLException;

public final class ClientLookupService {
    public static final EmployeeRole REQUIRED_ROLE = EmployeeRole.OFFICE;

    private final AuthService auth;
    private final ClientRepository clients;

    public ClientLookupService(AuthService auth, ClientRepository clients) {
        this.auth = auth;
        this.clients = clients;
    }

    public ClientSummary findById(AuthService.Session session, BigInteger clientId) throws SQLException {
        try (Connection connection = ConnectionFactory.open()) {
            connection.setAutoCommit(false);
            try {
                auth.requirePermission(connection, session, REQUIRED_ROLE);
                ClientSummary client = clients.findById(connection, clientId);
                connection.commit();
                return client;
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
}
