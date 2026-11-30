package com.Travel.util;

import com.Travel.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Input validation utility for email addresses, password strength, required fields,
 * and bounded numeric values.
 */
public final class Validator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private Validator() {
        // Utility class; prevent instantiation
    }

    /**
     * Ensures that the given string is neither {@code null} nor blank.
     *
     * @param value     input string to validate
     * @param fieldName human-readable field label for error reporting
     * @return trimmed non-blank value
     * @throws ValidationException if {@code value} is {@code null} or blank
     */
    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    /**
     * Checks whether a string matches a valid email address format.
     *
     * @param email email string to check
     * @return {@code true} if valid; {@code false} otherwise
     */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /**
     * Validates that the provided email is non-blank and well-formed.
     *
     * @param email raw email input
     * @return trimmed email address
     * @throws ValidationException if the email is missing or malformed
     */
    public static String validateEmail(String email) {
        String trimmed = requireNonBlank(email, "Email");
        if (!isValidEmail(trimmed)) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return trimmed;
    }

    /**
     * Checks whether a password meets minimum strength rules:
     * at least 8 characters, containing an uppercase letter, a lowercase letter, and a digit.
     *
     * @param password password candidate
     * @return {@code true} if the password satisfies all strength rules
     */
    public static boolean isStrongPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            return false;
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isUpperCase(ch)) {
                hasUpper = true;
            } else if (Character.isLowerCase(ch)) {
                hasLower = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            }
        }
        return hasUpper && hasLower && hasDigit;
    }

    /**
     * Evaluates a password candidate on a 0–4 strength scale ({@code Weak}, {@code Fair},
     * {@code Good}, {@code Strong}) based on length, mixed case, digits, and special characters.
     *
     * @param password password candidate (may be {@code null})
     * @return strength label ({@code Weak}, {@code Fair}, {@code Good}, or {@code Strong})
     */
    public static String evaluatePasswordStrength(String password) {
        if (password == null || password.isEmpty()) {
            return "Weak";
        }
        int score = 0;
        if (password.length() >= MIN_PASSWORD_LENGTH) {
            score++;
        }
        if (password.chars().anyMatch(Character::isUpperCase)
                && password.chars().anyMatch(Character::isLowerCase)) {
            score++;
        }
        if (password.chars().anyMatch(Character::isDigit)) {
            score++;
        }
        if (password.length() >= 10 && password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch))) {
            score++;
        }
        return switch (score) {
            case 4 -> "Strong";
            case 3 -> "Good";
            case 2 -> "Fair";
            default -> "Weak";
        };
    }

    /**
     * Validates that a password is present and meets password strength rules.
     *
     * @param password raw password input
     * @return validated password
     * @throws ValidationException if the password is blank or too weak
     */
    public static String validatePasswordStrength(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password is required.");
        }
        if (!isStrongPassword(password)) {
            throw new ValidationException(
                    "Password must be at least 8 characters and include uppercase, lowercase, and a digit.");
        }
        return password;
    }

    /**
     * Parses an integer parameter and ensures it falls within [{@code min}, {@code max}].
     *
     * @param rawValue  raw string input
     * @param fieldName human-readable field label
     * @param min       minimum allowed value (inclusive)
     * @param max       maximum allowed value (inclusive)
     * @return parsed integer within range
     * @throws ValidationException if missing, non-numeric, or out of range
     */
    public static int validateIntRange(String rawValue, String fieldName, int min, int max) {
        String trimmed = requireNonBlank(rawValue, fieldName);
        int parsed;
        try {
            parsed = Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid number.");
        }
        if (parsed < min || parsed > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return parsed;
    }
}
