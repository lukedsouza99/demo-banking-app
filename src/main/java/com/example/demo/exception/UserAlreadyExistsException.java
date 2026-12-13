package com.example.demo.exception;

/**
 * Exception for when a new user attempts to register with the same username as an existing user.
 */
public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}
