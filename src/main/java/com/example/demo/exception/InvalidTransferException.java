package com.example.demo.exception;

/**
 * Exception for when there are issues with an attempted transfer.
 */
public class InvalidTransferException extends RuntimeException {
    public InvalidTransferException(String message) {
        super(message);
    }
}
