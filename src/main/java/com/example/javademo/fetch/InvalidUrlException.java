package com.example.javademo.fetch;

/** The submitted URL is malformed or uses a disallowed scheme/host. */
public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String message) {
        super(message);
    }
}
