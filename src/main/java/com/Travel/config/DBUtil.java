package com.Travel.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Legacy database connection wrapper retained for backward compatibility.
 *
 * @deprecated Use {@link DBConnection#getConnection()} instead.
 */
@Deprecated
public final class DBUtil {

    private DBUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Delegates to {@link DBConnection#getConnection()}.
     *
     * @return active JDBC connection
     * @throws SQLException if obtaining the connection fails
     * @deprecated Use {@link DBConnection#getConnection()} instead.
     */
    @Deprecated
    public static Connection getConnection() throws SQLException {
        return DBConnection.getConnection();
    }
}
