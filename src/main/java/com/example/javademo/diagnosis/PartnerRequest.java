package com.example.javademo.diagnosis;

/**
 * Create/update payload. {@code command} is either a whitespace-separated string
 * (split into an argv, matching how the legacy config stores it) or an array of
 * argv tokens.
 */
public record PartnerRequest(String name, String address, Object command) {
}
