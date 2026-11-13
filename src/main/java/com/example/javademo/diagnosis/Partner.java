package com.example.javademo.diagnosis;

import java.util.List;

/**
 * An admin-maintained partner. {@code command} is a raw argv template; a
 * standalone {@code {address}} element is replaced with {@code address} when a
 * diagnosis runs.
 */
public record Partner(long id, String name, String address, List<String> command, long createdAt) {
}
