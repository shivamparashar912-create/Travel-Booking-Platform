package com.Travel.dao.impl;

import com.Travel.config.DBConnection;
import com.Travel.dao.UserDAO;
import com.Travel.exception.DataAccessException;
import com.Travel.model.User;
import com.Travel.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserDAO} backed by MySQL.
 */
public class UserDAOImpl implements UserDAO {

    private static final String SELECT_BY_EMAIL_SQL =
            "SELECT id, name, email, password, role FROM users WHERE email = ?";
    private static final String EXISTS_BY_EMAIL_SQL =
            "SELECT 1 FROM users WHERE email = ?";
    private static final String INSERT_USER_SQL =
            "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";
    private static final String UPDATE_PASSWORD_SQL =
            "UPDATE users SET password = ? WHERE id = ?";

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<User> findByEmail(String email) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    User user = new User(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("password"),
                            rs.getString("role")
                    );
                    return Optional.of(user);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by email.", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean existsByEmail(String email) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(EXISTS_BY_EMAIL_SQL)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check user existence.", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean authenticateUser(String email, String password) {
        return findByEmail(email)
                .map(user -> PasswordUtil.verifyPassword(password, user.getPassword()))
                .orElse(false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User save(User user) {
        String role = (user.getRole() == null || user.getRole().isBlank()) ? "traveler" : user.getRole();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_USER_SQL, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, user.getName());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            stmt.setString(4, role);

            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getInt(1));
                }
            }
            user.setRole(role);
            return user;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save user.", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean updatePassword(int userId, String newPasswordHash) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_PASSWORD_SQL)) {

            stmt.setString(1, newPasswordHash);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update user password.", e);
        }
    }
}
