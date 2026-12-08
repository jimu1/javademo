package com.example.javademo.partnersync;

import java.util.Map;

public record SyncTask(long id, String partnerCode, String callbackUrl, Map<String, String> headers,
                       int timeoutMs, int retries, String notificationUrl, long createdAt) { }
