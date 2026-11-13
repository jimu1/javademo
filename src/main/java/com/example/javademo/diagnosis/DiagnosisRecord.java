package com.example.javademo.diagnosis;

/**
 * One connectivity diagnosis for a partner: the command outcome, how long it
 * took, and a truncated summary of its output (never the full output).
 */
public record DiagnosisRecord(long id, long partnerId, String status, int exitCode, long durationMs,
                              String outputSummary, long timestamp) {
}
