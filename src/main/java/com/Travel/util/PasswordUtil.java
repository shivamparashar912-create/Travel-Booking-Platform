package com.Travel.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utility for hashing passwords with BCrypt and verifying both BCrypt hashes
 * and legacy plain-text passwords during one-time migration.
 */
public final class PasswordUtil {

    private static final int BCRYPT_WORK_FACTOR = 12;

    private PasswordUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Hashes a plain-text password using BCrypt with a random salt.
     *
     * @param plainPassword raw password
     * @return BCrypt hash string
     * @throws IllegalArgumentException if {@code plainPassword} is {@code null} or empty
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_WORK_FACTOR));
    }

    /**
     * Checks whether a stored password value is already a BCrypt hash.
     *
     * @param storedPassword stored credential from the database
     * @return {@code true} if the value starts with a standard BCrypt prefix
     */
    public static boolean isBcryptHash(String storedPassword) {
        return storedPassword != null
                && (storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$"));
    }

    /**
     * Verifies a candidate plain-text password against a stored BCrypt hash
     * or legacy plain-text password.
     *
     * @param plainPassword  candidate password provided by the user
     * @param storedPassword stored hash or legacy plain-text password
     * @return {@code true} if the candidate matches; {@code false} otherwise
     */
    public static boolean verifyPassword(String plainPassword, String storedPassword) {
        if (plainPassword == null || storedPassword == null) {
            return false;
        }
        if (isBcryptHash(storedPassword)) {
            try {
                return BCrypt.checkpw(plainPassword, storedPassword);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        return plainPassword.equals(storedPassword);
    }
}
