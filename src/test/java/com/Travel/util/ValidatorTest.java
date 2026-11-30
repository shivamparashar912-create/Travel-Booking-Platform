package com.Travel.util;

import com.Travel.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link Validator}.
 */
class ValidatorTest {

    /**
     * Verifies valid email acceptance and rejection of blank or malformed email addresses.
     */
    @Test
    void shouldValidateEmailFormat() {
        assertEquals("traveler@example.com", Validator.validateEmail("  traveler@example.com  "));
        assertTrue(Validator.isValidEmail("user.name+tag@domain.co.in"));
        assertFalse(Validator.isValidEmail("not-an-email"));
        assertThrows(ValidationException.class, () -> Validator.validateEmail(" "));
        assertThrows(ValidationException.class, () -> Validator.validateEmail("bad@domain"));
    }

    /**
     * Verifies password strength enforcement and required-field validation.
     */
    @Test
    void shouldValidatePasswordStrengthAndRequiredFields() {
        assertTrue(Validator.isStrongPassword("Travel@2026"));
        assertEquals("Travel@2026", Validator.validatePasswordStrength("Travel@2026"));

        assertFalse(Validator.isStrongPassword("short1A"));
        assertFalse(Validator.isStrongPassword("alllowercase1"));
        assertFalse(Validator.isStrongPassword("NoDigitsHere"));
        assertThrows(ValidationException.class, () -> Validator.validatePasswordStrength("weakpass"));

        assertEquals("Goa", Validator.requireNonBlank(" Goa ", "Destination"));
        assertThrows(ValidationException.class, () -> Validator.requireNonBlank("   ", "Destination"));
    }

    /**
     * Verifies password strength tier scoring across Weak, Fair, Good, and Strong inputs.
     */
    @Test
    void shouldEvaluatePasswordStrengthTiers() {
        assertEquals("Weak", Validator.evaluatePasswordStrength(""));
        assertEquals("Weak", Validator.evaluatePasswordStrength("abc"));
        assertEquals("Fair", Validator.evaluatePasswordStrength("Abcdefgh"));
        assertEquals("Good", Validator.evaluatePasswordStrength("Abcdefg1"));
        assertEquals("Strong", Validator.evaluatePasswordStrength("Travel@2026"));
    }
}
