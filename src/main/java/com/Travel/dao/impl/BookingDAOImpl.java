package com.Travel.dao.impl;

import com.Travel.config.DBConnection;
import com.Travel.dao.BookingDAO;
import com.Travel.exception.DataAccessException;
import com.Travel.model.Booking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link BookingDAO} backed by the MySQL {@code bookings} table.
 */
public class BookingDAOImpl implements BookingDAO {

    private static final String SELECT_USER_ID_SQL = "SELECT id FROM users WHERE email = ?";
    private static final String SELECT_MATCHING_LISTING_SQL =
            "SELECT id FROM listings WHERE status = 'approved' AND title LIKE ? ORDER BY id LIMIT 1";
    private static final String SELECT_FIRST_APPROVED_LISTING_SQL =
            "SELECT id FROM listings WHERE status = 'approved' ORDER BY id LIMIT 1";
    private static final String INSERT_BOOKING_SQL =
            "INSERT INTO bookings (traveler_id, listing_id, status) VALUES (?, ?, ?)";
    private static final String SELECT_BY_EMAIL_SQL =
            "SELECT b.id, b.traveler_id, b.listing_id, b.booking_date, b.status, u.email, l.title "
                    + "FROM bookings b "
                    + "JOIN users u ON b.traveler_id = u.id "
                    + "JOIN listings l ON b.listing_id = l.id "
                    + "WHERE u.email = ? "
                    + "ORDER BY b.booking_date DESC";

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean createBooking(Booking booking) {
        try (Connection conn = DBConnection.getConnection()) {
            int travelerId = booking.getTravelerId() > 0
                    ? booking.getTravelerId()
                    : findTravelerIdByEmail(conn, booking.getUserEmail());
            if (travelerId <= 0) {
                return false;
            }

            int listingId = booking.getListingId() > 0
                    ? booking.getListingId()
                    : findListingIdForDestination(conn, booking.getDestination());
            if (listingId <= 0) {
                return false;
            }

            String status = (booking.getStatus() == null || booking.getStatus().isBlank())
                    ? "confirmed"
                    : booking.getStatus();

            try (PreparedStatement stmt = conn.prepareStatement(INSERT_BOOKING_SQL, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, travelerId);
                stmt.setInt(2, listingId);
                stmt.setString(3, status);

                int rowsAffected = stmt.executeUpdate();
                if (rowsAffected > 0) {
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            booking.setId(keys.getInt(1));
                        }
                    }
                    booking.setTravelerId(travelerId);
                    booking.setListingId(listingId);
                    booking.setStatus(status);
                    return true;
                }
                return false;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create booking.", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Booking> findByTravelerEmail(String email) {
        List<Booking> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Booking booking = new Booking();
                    booking.setId(rs.getInt("id"));
                    booking.setTravelerId(rs.getInt("traveler_id"));
                    booking.setListingId(rs.getInt("listing_id"));
                    booking.setUserEmail(rs.getString("email"));
                    booking.setDestination(rs.getString("title"));
                    booking.setStatus(rs.getString("status"));
                    Timestamp ts = rs.getTimestamp("booking_date");
                    if (ts != null) {
                        booking.setBookingDate(ts.toLocalDateTime());
                    }
                    results.add(booking);
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to retrieve bookings.", e);
        }
    }

    private int findTravelerIdByEmail(Connection conn, String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return -1;
        }
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_USER_ID_SQL)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("id") : -1;
            }
        }
    }

    private int findListingIdForDestination(Connection conn, String destination) throws SQLException {
        if (destination != null && !destination.isBlank()) {
            try (PreparedStatement stmt = conn.prepareStatement(SELECT_MATCHING_LISTING_SQL)) {
                stmt.setString(1, "%" + destination.trim() + "%");
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("id");
                    }
                }
            }
        }
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_FIRST_APPROVED_LISTING_SQL);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt("id") : -1;
        }
    }
}
