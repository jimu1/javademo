package com.example.javademo.partnersync;

import java.util.Map;

public record SyncTaskRequest(String partnerCode, String callbackUrl, Map<String, String> headers,
                              Integer timeoutMs, Integer retries, String notificationUrl) { }
