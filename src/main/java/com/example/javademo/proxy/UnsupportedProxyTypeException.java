package com.example.javademo.proxy;

/** The upstream response media type is not in the proxy allowlist. */
public class UnsupportedProxyTypeException extends RuntimeException {

    public UnsupportedProxyTypeException(String message) {
        super(message);
    }
}
