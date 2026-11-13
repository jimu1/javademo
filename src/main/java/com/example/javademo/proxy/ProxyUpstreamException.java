package com.example.javademo.proxy;

/** The upstream service was unreachable or answered with a non-2xx status. */
public class ProxyUpstreamException extends RuntimeException {

    public ProxyUpstreamException(String message) {
        super(message);
    }

    public ProxyUpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
