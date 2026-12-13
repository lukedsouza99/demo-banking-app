package com.example.demo.exception;

/**
 * Exception for when there are insufficient funds in an account for an attempted transfer.
 */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
