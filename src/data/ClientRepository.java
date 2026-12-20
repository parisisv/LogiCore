package data;

import domain.ClientTier;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class ClientRepository {
    private static final String FIND_BY_ID_SQL =
            "SELECT client_id, client_name, pricing_tier FROM client WHERE client_id = ?";

    public ClientSummary findById(BigInteger clientId) throws SQLException {
        if (clientId == null || clientId.signum() <= 0) {
            throw new IllegalArgumentException("Enter a positive client ID.");
        }

        try (Connection connection = ConnectionFactory.open();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_SQL)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }

                BigInteger id = resultSet.getBigDecimal("client_id").toBigIntegerExact();
                String name = resultSet.getString("client_name");
                String tierCode = resultSet.getString("pricing_tier");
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
    }
}
