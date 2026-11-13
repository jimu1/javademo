package com.example.javademo.healthcheck;

/** Outcome of a health-check command run. */
public record HealthResult(boolean ok, int exitCode, String status, String output) {
}
