package com.example.javademo.fetch;

/** The fetched response exceeded the configured size limit. */
public class MaxSizeExceededException extends RuntimeException {

    public MaxSizeExceededException(String message) {
        super(message);
    }
}
