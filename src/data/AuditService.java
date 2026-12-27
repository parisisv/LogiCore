package data;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public final class AuditService {
    public void record(Connection connection, BigInteger actorId, String action, String entityType,
            BigInteger entityId, String details, BigInteger targetEmployeeId) throws SQLException {
        String sql = "INSERT INTO audit_log (occurred_at, actor_id, action_code, entity_type, "
                + "entity_key, details, target_employee_id) VALUES (UTC_TIMESTAMP(6), ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(actorId));
            statement.setString(2, action);
            statement.setString(3, entityType);
            statement.setString(4, entityId.toString());
            statement.setString(5, details);
            if (targetEmployeeId == null) {
                statement.setNull(6, Types.DECIMAL);
            } else {
                statement.setBigDecimal(6, new BigDecimal(targetEmployeeId));
            }
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new SQLException("Audit entry could not be saved.", exception.getSQLState(), exception);
        }
    }
}
