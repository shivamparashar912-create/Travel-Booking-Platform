package com.Travel.service;

import com.Travel.dao.UserDAO;
import com.Travel.dao.impl.UserDAOImpl;
import com.Travel.exception.AuthenticationException;
import com.Travel.exception.DuplicateUserException;
import com.Travel.model.User;
import com.Travel.util.GoogleTokenVerifier;
import com.Travel.util.GoogleTokenVerifier.GoogleUserInfo;
import com.Travel.util.PasswordUtil;
import com.Travel.util.Validator;

import java.util.Optional;
import java.util.UUID;

/**
 * Service layer encapsulating user registration, BCrypt password verification
 * (with one-time legacy plain-text hash upgrade), and server-side Google Sign-In.
 */
public class UserService {

    private static final String DEFAULT_ROLE = "traveler";
    private static final String DEFAULT_SIGNUP_NAME = "Traveler";
    private static final String LEGACY_GOOGLE_MARKER = "GOOGLE_AUTH_SSO";

    private final UserDAO userDAO;
    private final GoogleTokenVerifier googleTokenVerifier;

    /**
     * Creates a {@link UserService} using default JDBC {@link UserDAOImpl} and {@link GoogleTokenVerifier}.
     */
    public UserService() {
        this(new UserDAOImpl(), new GoogleTokenVerifier());
    }

    /**
     * Creates a {@link UserService} with an injected {@link UserDAO}.
     *
     * @param userDAO user data access object
     */
    public UserService(UserDAO userDAO) {
        this(userDAO, new GoogleTokenVerifier());
    }

    /**
     * Creates a {@link UserService} with injected {@link UserDAO} and {@link GoogleTokenVerifier}.
     *
     * @param userDAO             user data access object
     * @param googleTokenVerifier Google ID token verifier
     */
    public UserService(UserDAO userDAO, GoogleTokenVerifier googleTokenVerifier) {
        this.userDAO = userDAO;
        this.googleTokenVerifier = googleTokenVerifier;
    }

    /**
     * Registers a new traveler account with a BCrypt-hashed password after validating
     * email format, password strength, and email uniqueness.
     *
     * @param name     optional display name (defaults to {@code Traveler} if blank)
     * @param email    user email address
     * @param password chosen plain-text password
     * @return persisted {@link User}
     */
    public User register(String name, String email, String password) {
        String validEmail = Validator.validateEmail(email);
        String validPassword = Validator.validatePasswordStrength(password);
        String displayName = (name == null || name.isBlank()) ? DEFAULT_SIGNUP_NAME : name.trim();

        if (userDAO.existsByEmail(validEmail)) {
            throw new DuplicateUserException("Error: Email ID already exists! Please go to Login.");
        }

        String hashedPassword = PasswordUtil.hashPassword(validPassword);
        User user = new User(displayName, validEmail, hashedPassword, DEFAULT_ROLE);
        return userDAO.save(user);
    }

    /**
     * Authenticates an existing user with email and password.
     * If the stored password is a legacy plain-text value and matches, it is upgraded
     * once to a BCrypt hash in the database.
     *
     * @param email    user email address
     * @param password candidate plain-text password
     * @return authenticated {@link User}
     */
    public User login(String email, String password) {
        String validEmail = Validator.validateEmail(email);
        String validPassword = Validator.requireNonBlank(password, "Password");

        Optional<User> existing = userDAO.findByEmail(validEmail);
        if (existing.isEmpty()) {
            throw new AuthenticationException(
                    "Error: Invalid email/password, or user does not exist. Sign up first!");
        }

        User user = existing.get();
        String storedPassword = user.getPassword();
        if (LEGACY_GOOGLE_MARKER.equals(storedPassword)
                || !PasswordUtil.verifyPassword(validPassword, storedPassword)) {
            throw new AuthenticationException(
                    "Error: Invalid email/password, or user does not exist. Sign up first!");
        }

        if (!PasswordUtil.isBcryptHash(storedPassword)) {
            String upgradedHash = PasswordUtil.hashPassword(validPassword);
            userDAO.updatePassword(user.getId(), upgradedHash);
            user.setPassword(upgradedHash);
        }

        return user;
    }

    /**
     * Verifies a Google Sign-In ID token on the server and signs in or creates the user.
     *
     * @param idToken raw Google ID token JWT
     * @return authenticated or newly created {@link User}
     */
    public User loginWithGoogle(String idToken) {
        GoogleUserInfo verifiedUser = googleTokenVerifier.verify(idToken);
        return userDAO.findByEmail(verifiedUser.email())
                .orElseGet(() -> {
                    String unguessableHash = PasswordUtil.hashPassword(UUID.randomUUID().toString());
                    return userDAO.save(new User(
                            verifiedUser.name(),
                            verifiedUser.email(),
                            unguessableHash,
                            DEFAULT_ROLE
                    ));
                });
    }
}
