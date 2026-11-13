package com.example.javademo.proxy;

/** A validated upstream resource: its normalized media type and bounded body. */
public record ProxyResource(String contentType, byte[] body) {

    public long size() {
        return body.length;
    }
}
