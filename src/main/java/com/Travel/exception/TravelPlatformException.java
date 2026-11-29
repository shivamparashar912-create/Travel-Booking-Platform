package com.Travel.exception;

/**
 * Base runtime exception for domain and infrastructure errors in the Travel Booking Platform.
 */
public class TravelPlatformException extends RuntimeException {

    /**
     * Constructs a new exception with the specified detail message.
     *
     * @param message descriptive error message
     */
    public TravelPlatformException(String message) {
        super(message);
    }

    /**
     * Constructs a new exception with the specified detail message and cause.
     *
     * @param message descriptive error message
     * @param cause   underlying throwable cause
     */
    public TravelPlatformException(String message, Throwable cause) {
        super(message, cause);
    }
}
