package com.example.javademo.fetch;

/** A network/IO failure while fetching the target URL. */
public class FetchException extends RuntimeException {

    public FetchException(String message) {
        super(message);
    }

    public FetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
