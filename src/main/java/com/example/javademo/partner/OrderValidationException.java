package com.example.javademo.partner;

/** Raised when a partner order payload is malformed or misses required fields. */
public class OrderValidationException extends RuntimeException {

    public OrderValidationException(String message) {
        super(message);
    }
}
