package com.Travel.dao;

import com.Travel.model.User;

import java.util.Optional;

/**
 * Data Access Object interface for {@link User} persistence operations.
 */
public interface UserDAO {

    /**
     * Finds a user by unique email address.
     *
     * @param email user email address
     * @return {@link Optional} containing the matching user, or empty if not found
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks whether a user account exists for the given email address.
     *
     * @param email user email address
     * @return {@code true} if an account exists; {@code false} otherwise
     */
    boolean existsByEmail(String email);

    /**
     * Verifies whether a user exists with matching email and password credentials.
     *
     * @param email    user email address
     * @param password user password
     * @return {@code true} if credentials match; {@code false} otherwise
     */
    boolean authenticateUser(String email, String password);

    /**
     * Persists a new {@link User} record and populates its generated ID.
     *
     * @param user user entity to save
     * @return saved user with generated ID
     */
    User save(User user);

    /**
     * Updates the stored password hash for an existing user.
     *
     * @param userId          database user ID
     * @param newPasswordHash BCrypt password hash
     * @return {@code true} if the row was updated; {@code false} otherwise
     */
    boolean updatePassword(int userId, String newPasswordHash);
}
