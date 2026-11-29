package com.Travel.service;

import com.Travel.dao.UserDAO;
import com.Travel.dao.impl.UserDAOImpl;
import com.Travel.exception.AuthenticationException;
import com.Travel.exception.DuplicateUserException;
import com.Travel.model.User;
import com.Travel.util.Validator;

import java.util.Optional;

/**
 * Service layer encapsulating user registration, credential login, and Google sign-in rules.
 */
public class UserService {

    private static final String DEFAULT_ROLE = "traveler";
    private static final String DEFAULT_SIGNUP_NAME = "Traveler";
    private static final String GOOGLE_DEFAULT_NAME = "Google User";
    private static final String GOOGLE_SSO_MARKER = "GOOGLE_AUTH_SSO";

    private final UserDAO userDAO;

    /**
     * Creates a {@link UserService} using the default JDBC {@link UserDAOImpl}.
     */
    public UserService() {
        this(new UserDAOImpl());
    }

    /**
     * Creates a {@link UserService} with an injected {@link UserDAO}.
     *
     * @param userDAO user data access object
     */
    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Registers a new traveler account after validating email, password strength, and uniqueness.
     *
     * @param name     optional display name (defaults to {@code Traveler} if blank)
     * @param email    user email address
     * @param password chosen password
     * @return persisted {@link User}
     */
    public User register(String name, String email, String password) {
        String validEmail = Validator.validateEmail(email);
        String validPassword = Validator.validatePasswordStrength(password);
        String displayName = (name == null || name.isBlank()) ? DEFAULT_SIGNUP_NAME : name.trim();

        if (userDAO.existsByEmail(validEmail)) {
            throw new DuplicateUserException("Error: Email ID already exists! Please go to Login.");
        }

        User user = new User(displayName, validEmail, validPassword, DEFAULT_ROLE);
        return userDAO.save(user);
    }

    /**
     * Authenticates an existing user with email and password.
     *
     * @param email    user email address
     * @param password user password
     * @return authenticated {@link User}
     */
    public User login(String email, String password) {
        String validEmail = Validator.validateEmail(email);
        String validPassword = Validator.requireNonBlank(password, "Password");

        Optional<User> existing = userDAO.findByEmail(validEmail);
        if (existing.isEmpty() || !validPassword.equals(existing.get().getPassword())) {
            throw new AuthenticationException(
                    "Error: Invalid email/password, or user does not exist. Sign up first!");
        }
        return existing.get();
    }

    /**
     * Signs in a Google account, creating a traveler record on first sign-in.
     *
     * @param email Google account email address
     * @return existing or newly created {@link User}
     */
    public User loginWithGoogle(String email) {
        String validEmail = Validator.validateEmail(email);
        return userDAO.findByEmail(validEmail)
                .orElseGet(() -> userDAO.save(
                        new User(GOOGLE_DEFAULT_NAME, validEmail, GOOGLE_SSO_MARKER, DEFAULT_ROLE)));
    }
}
