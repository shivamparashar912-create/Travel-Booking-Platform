package com.Travel.service;

import com.Travel.dao.UserDAO;
import com.Travel.exception.AuthenticationException;
import com.Travel.model.User;
import com.Travel.util.GoogleTokenVerifier;
import com.Travel.util.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for BCrypt password hashing and legacy plain-text password migration in {@link UserService}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDAO userDAO;

    @Mock
    private GoogleTokenVerifier googleTokenVerifier;

    /**
     * Verifies that registration hashes the password with BCrypt and login accepts the BCrypt hash.
     */
    @Test
    void shouldHashPasswordWithBcryptOnRegistrationAndVerifyLogin() {
        UserService service = new UserService(userDAO, googleTokenVerifier);
        when(userDAO.existsByEmail("alice@example.com")).thenReturn(false);
        when(userDAO.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10);
            return u;
        });

        User saved = service.register("Alice", "alice@example.com", "StrongPass1");

        assertNotEquals("StrongPass1", saved.getPassword());
        assertTrue(PasswordUtil.isBcryptHash(saved.getPassword()));
        assertTrue(PasswordUtil.verifyPassword("StrongPass1", saved.getPassword()));

        when(userDAO.findByEmail("alice@example.com")).thenReturn(Optional.of(saved));
        User loggedIn = service.login("alice@example.com", "StrongPass1");
        assertEquals("alice@example.com", loggedIn.getEmail());
        verify(userDAO, never()).updatePassword(eq(10), any());
    }

    /**
     * Verifies that a legacy plain-text password authenticates once and is upgraded to a BCrypt hash.
     */
    @Test
    void shouldUpgradeLegacyPlainTextPasswordToBcryptOnLogin() {
        UserService service = new UserService(userDAO, googleTokenVerifier);
        User legacyUser = new User(42, "Legacy User", "legacy@example.com", "oldPlainSecret", "traveler");
        when(userDAO.findByEmail("legacy@example.com")).thenReturn(Optional.of(legacyUser));
        when(userDAO.updatePassword(eq(42), any())).thenReturn(true);

        User authenticated = service.login("legacy@example.com", "oldPlainSecret");

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userDAO).updatePassword(eq(42), hashCaptor.capture());
        String upgradedHash = hashCaptor.getValue();

        assertTrue(PasswordUtil.isBcryptHash(upgradedHash));
        assertTrue(PasswordUtil.verifyPassword("oldPlainSecret", upgradedHash));
        assertEquals(upgradedHash, authenticated.getPassword());

        assertThrows(AuthenticationException.class,
                () -> service.login("legacy@example.com", "wrongPassword"));
    }
}
