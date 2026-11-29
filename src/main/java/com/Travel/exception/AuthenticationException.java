package com.Travel.exception;

/**
 * Thrown when user authentication fails due to invalid credentials or missing account.
 */
public class AuthenticationException extends TravelPlatformException {

    /**
     * Constructs a new {@link AuthenticationException} with a detail message.
     *
     * @param message authentication error description
     */
    public AuthenticationException(String message) {
        super(message);
    }
}
