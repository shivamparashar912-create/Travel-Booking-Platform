package com.Travel.exception;

/**
 * Thrown when a persistence or database operation fails unexpectedly.
 */
public class DataAccessException extends TravelPlatformException {

    /**
     * Constructs a new {@link DataAccessException} with a detail message and underlying cause.
     *
     * @param message persistence error description
     * @param cause   underlying SQL or I/O exception
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
