package com.Travel.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central JDBC connection factory for the Travel Booking Platform.
 * <p>
 * Reads database connection parameters ({@code DB_URL}, {@code DB_USER}, and
 * {@code DB_PASSWORD}) from {@link AppConfig} so no credentials are hardcoded.
 * </p>
 */
public final class DBConnection {

    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";

    private DBConnection() {
        // Utility class; prevent instantiation
    }

    /**
     * Opens and returns a new JDBC {@link Connection} to MySQL using {@link AppConfig}.
     *
     * @return active JDBC connection
     * @throws SQLException if configuration is missing, the MySQL driver is unavailable,
     *                      or opening the connection fails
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
