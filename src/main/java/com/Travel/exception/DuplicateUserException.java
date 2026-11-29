package com.Travel.exception;

/**
 * Thrown when attempting to register an account with an email address that already exists.
 */
public class DuplicateUserException extends TravelPlatformException {

    /**
     * Constructs a new {@link DuplicateUserException} with a detail message.
     *
     * @param message duplicate user error description
     */
    public DuplicateUserException(String message) {
        super(message);
    }
}
