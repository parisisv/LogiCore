package data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConnectionFactory {
    private static final String URL_SETTING = "LOGICORE_DB_URL";
    private static final String USER_SETTING = "LOGICORE_DB_USER";
    private static final String PASSWORD_SETTING = "LOGICORE_DB_PASSWORD";

    private ConnectionFactory() {
    }

    public static Connection open() throws SQLException {
        String url = requiredSetting(URL_SETTING);
        String user = requiredSetting(USER_SETTING);
        String password = requiredSetting(PASSWORD_SETTING);

        if (!url.startsWith("jdbc:mysql://")) {
            throw new SQLException(URL_SETTING + " must be a MySQL JDBC URL.");
        }

        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredSetting(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Missing required local setting " + name + ".");
        }
        return value;
    }
}
