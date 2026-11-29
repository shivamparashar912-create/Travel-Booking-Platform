package com.Travel.dao.impl;

import com.Travel.config.DBConnection;
import com.Travel.dao.TransactionDAO;
import com.Travel.exception.DataAccessException;
import com.Travel.model.Transaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link TransactionDAO} backed by the MySQL {@code transactions} table.
 */
public class TransactionDAOImpl implements TransactionDAO {

    private static final String SELECT_USER_ID_SQL = "SELECT id FROM users WHERE email = ?";
    private static final String INSERT_TRANSACTION_SQL =
            "INSERT INTO transactions "
                    + "(booking_id, user_id, razorpay_order_id, razorpay_payment_id, item_name, amount, currency, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_BY_EMAIL_SQL =
            "SELECT t.id, t.booking_id, t.user_id, u.email, t.razorpay_order_id, t.razorpay_payment_id, "
                    + "t.item_name, t.amount, t.currency, t.status, t.created_at "
                    + "FROM transactions t "
                    + "JOIN users u ON t.user_id = u.id "
                    + "WHERE u.email = ? "
                    + "ORDER BY t.created_at DESC, t.id DESC";

    /**
     * {@inheritDoc}
     */
    @Override
    public Transaction save(Transaction transaction) {
        try (Connection conn = DBConnection.getConnection()) {
            int userId = transaction.getUserId() > 0
                    ? transaction.getUserId()
                    : findUserIdByEmail(conn, transaction.getUserEmail());
            if (userId <= 0) {
                throw new DataAccessException("User not found for transaction.", null);
            }

            try (PreparedStatement stmt = conn.prepareStatement(
                    INSERT_TRANSACTION_SQL, Statement.RETURN_GENERATED_KEYS)) {
                if (transaction.getBookingId() != null && transaction.getBookingId() > 0) {
                    stmt.setInt(1, transaction.getBookingId());
                } else {
                    stmt.setNull(1, Types.INTEGER);
                }
                stmt.setInt(2, userId);
                stmt.setString(3, transaction.getOrderId());
                stmt.setString(4, transaction.getPaymentId());
                stmt.setString(5, transaction.getItemName());
                stmt.setBigDecimal(6, transaction.getAmount());
                stmt.setString(7, transaction.getCurrency() != null ? transaction.getCurrency() : "INR");
                stmt.setString(8, transaction.getStatus() != null ? transaction.getStatus() : "success");

                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        transaction.setId(keys.getInt(1));
                    }
                }
                transaction.setUserId(userId);
                return transaction;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save payment transaction.", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Transaction> findByUserEmail(String email) {
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Transaction tx = new Transaction();
                    tx.setId(rs.getInt("id"));
                    int bookingId = rs.getInt("booking_id");
                    tx.setBookingId(rs.wasNull() ? null : bookingId);
                    tx.setUserId(rs.getInt("user_id"));
                    tx.setUserEmail(rs.getString("email"));
                    tx.setOrderId(rs.getString("razorpay_order_id"));
                    tx.setPaymentId(rs.getString("razorpay_payment_id"));
                    tx.setItemName(rs.getString("item_name"));
                    tx.setAmount(rs.getBigDecimal("amount"));
                    tx.setCurrency(rs.getString("currency"));
                    tx.setStatus(rs.getString("status"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        tx.setCreatedAt(ts.toLocalDateTime());
                    }
                    list.add(tx);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch transaction history.", e);
        }
    }

    private int findUserIdByEmail(Connection conn, String email) throws SQLException {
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
}
