package com.Travel.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC connection helper that obtains MySQL connections using settings from {@link AppConfig}.
 */
public final class DBUtil {

    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";

    private DBUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Opens a new JDBC {@link Connection} to the configured MySQL database.
     *
     * @return active JDBC connection
     * @throws SQLException if database configuration is missing, the driver cannot be loaded,
     *                      or the connection attempt fails
     */
    public static Connection getConnection() throws SQLException {
        String url = AppConfig.getDbUrl();
        String user = AppConfig.getDbUser();
        String password = AppConfig.getDbPassword();

        if (url == null || user == null || password == null) {
            throw new SQLException(
                    "Database configuration missing. Set DB_URL, DB_USER, and DB_PASSWORD in config.properties or environment variables.");
        }

        try {
            Class.forName(MYSQL_DRIVER);
            return DriverManager.getConnection(url, user, password);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Driver not found", e);
        }
    }
}
