package data;

import domain.ClientTier;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class ClientRepository {
    private static final String FIND_BY_ID_SQL =
            "SELECT client_id, client_name, pricing_tier FROM client WHERE client_id = ?";

    public BigInteger insertDemoClient(Connection connection, String clientName) throws SQLException {
        String sql = "INSERT INTO client (client_name) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, clientName);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Client insert did not return an ID.");
                }
                return keys.getBigDecimal(1).toBigIntegerExact();
            }
        }
    }

    public ClientSummary findById(BigInteger clientId) throws SQLException {
        BigDecimal key = clientKey(clientId);
        try (Connection connection = ConnectionFactory.open()) {
            return readById(connection, key);
        }
    }

    public ClientSummary findById(Connection connection, BigInteger clientId) throws SQLException {
        return readById(connection, clientKey(clientId));
    }

    private static BigDecimal clientKey(BigInteger clientId) {
        if (clientId == null || clientId.signum() <= 0) {
            throw new IllegalArgumentException("Enter a positive client ID.");
        }
        return new BigDecimal(clientId);
    }

    private ClientSummary readById(Connection connection, BigDecimal key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_SQL)) {
            statement.setBigDecimal(1, key);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }

                return readSummary(resultSet);
            }
        }
    }

    static ClientSummary readSummary(ResultSet row) throws SQLException {
        BigInteger id = row.getBigDecimal("client_id").toBigIntegerExact();
        String name = row.getString("client_name");
        String tierCode = row.getString("pricing_tier");
        if (tierCode == null) {
            throw new SQLException("The client row is missing its pricing tier.");
        }
        ClientTier tier;
        try {
            tier = ClientTier.valueOf(tierCode);
        } catch (IllegalArgumentException exception) {
            throw new SQLException("The client row contains an unsupported pricing tier.", exception);
        }
        return new ClientSummary(id, name, tier);
    }
}
