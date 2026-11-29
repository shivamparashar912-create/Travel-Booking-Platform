package com.Travel.exception;

/**
 * Thrown when user input fails required-field, format, or strength validation.
 */
public class ValidationException extends TravelPlatformException {

    /**
     * Constructs a new {@link ValidationException} with a detail message.
     *
     * @param message validation failure description
     */
    public ValidationException(String message) {
        super(message);
    }
}
