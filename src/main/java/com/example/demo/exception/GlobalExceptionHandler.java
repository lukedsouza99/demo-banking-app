package com.example.demo.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Translates exceptions thrown by controllers and services into clean HTTP responses.
 * Response bodies deliberately contain short, fixed messages and never raw exception text,
 * stack traces or SQL details.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles a registration attempt with a username that is already taken.
     *
     * @return a 409 Conflict response.
     */
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }


    /**
     * Handles a request body that fails bean validation. Only the names of the invalid fields and
     * the constraint messages are returned, never the rejected values (which could be passwords).
     *
     * @return a 400 Bad Request response listing the invalid fields.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Invalid request");
        body.put("fields", fields);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }


    /**
     * Handles a database constraint violation. In practice this is the race where two simultaneous
     * registrations both pass the existence check and the second hits the UNIQUE constraint on username.
     * The exception message is not returned because it contains SQL and constraint names.
     *
     * @return a 409 Conflict response.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Username already exists"));
    }


    /**
     * Handles loading an account which does not exist.
     *
     * @return a 404 not found response.
     */
    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAccountNotFound(AccountNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Account not found"));
    }


    /**
     * Handles a transaction attempt with insufficient funds.
     *
     * @return a 422 error response.
     */
    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<Map<String, String>> handleInsufficientFunds(InsufficientFundsException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of("error", "Insufficient funds"));
    }


    /**
     * Handles a failed transaction attempt.
     *
     * @return a 400 response.
     */
    @ExceptionHandler(InvalidTransferException.class)
    public ResponseEntity<Map<String, String>> handleInvalidTransaction(InvalidTransferException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getLocalizedMessage()));
    }
}
