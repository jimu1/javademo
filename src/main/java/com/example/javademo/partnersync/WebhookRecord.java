package com.example.javademo.partnersync;

public record WebhookRecord(long id, long taskId, String status, String responseSummary, long createdAt) { }
