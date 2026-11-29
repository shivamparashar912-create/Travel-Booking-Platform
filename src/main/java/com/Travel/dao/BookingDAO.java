package com.Travel.dao;

import com.Travel.config.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for travel booking records.
 */
public class BookingDAO {

    private static final Logger LOGGER = Logger.getLogger(BookingDAO.class.getName());

    /**
     * Inserts a booking record into the {@code bookings} table.
     *
     * @param email       traveler email address
     * @param destination destination name
     * @param travelDate  requested travel date
     * @param travellers  number of travellers
     * @return {@code true} if the insert succeeded; {@code false} otherwise
     */
    public boolean createBooking(String email, String destination, String travelDate, String travellers) {
        String sql = "INSERT INTO bookings (user_email, destination, travel_date, travellers) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            stmt.setString(2, destination);
            stmt.setString(3, travelDate);
            stmt.setString(4, travellers);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating booking", e);
            return false;
        }
    }
}
