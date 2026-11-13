package com.example.javademo.fetch;

/** Outcome of a successful fetch: where the content landed and its size. */
public record FetchResult(String filePath, long size) {
}
