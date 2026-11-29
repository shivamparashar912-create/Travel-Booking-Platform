package com.Travel.exception;

/**
 * Thrown when a travel booking cannot be completed due to availability or business rule constraints.
 */
public class BookingException extends TravelPlatformException {

    /**
     * Constructs a new {@link BookingException} with a detail message.
     *
     * @param message booking error description
     */
    public BookingException(String message) {
        super(message);
    }
}
