package com.example.javademo.fetch;

/** The URL resolves to a private/link-local/metadata address and was refused. */
public class SsrfBlockedException extends RuntimeException {

    public SsrfBlockedException(String message) {
        super(message);
    }
}
