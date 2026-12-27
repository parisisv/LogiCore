package data;

import domain.EmployeeRole;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class EmployeeAccountRepository {
    public Account findByUsername(Connection connection, String username) throws SQLException {
        String sql = "SELECT employee_id, employee_name, password_hash, role_code, is_active "
                + "FROM employee_account WHERE username = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new Account(result.getBigDecimal("employee_id").toBigIntegerExact(),
                        result.getString("employee_name"), result.getString("password_hash"),
                        EmployeeRole.valueOf(result.getString("role_code")), result.getBoolean("is_active"));
            }
        }
    }

    public boolean hasActiveRole(Connection connection, BigInteger employeeId, EmployeeRole role)
            throws SQLException {
        String sql = "SELECT employee_id FROM employee_account "
                + "WHERE employee_id = ? AND is_active = TRUE AND role_code = ? FOR SHARE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(employeeId));
            statement.setString(2, role.name());
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public boolean hasAccounts(Connection connection) throws SQLException {
        String sql = "SELECT employee_id FROM employee_account LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    public BigInteger insert(Connection connection, String username, String employeeName,
            String passwordHash, EmployeeRole role) throws SQLException {
        String sql = "INSERT INTO employee_account (username, employee_name, password_hash, role_code) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            statement.setString(2, employeeName);
            statement.setString(3, passwordHash);
            statement.setString(4, role.name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Employee insert did not return an ID.");
                }
                return keys.getBigDecimal(1).toBigIntegerExact();
            }
        }
    }

    public record Account(BigInteger id, String employeeName, String passwordHash,
            EmployeeRole role, boolean active) {
        @Override
        public String toString() {
            return "Employee account " + id;
        }
    }
}
