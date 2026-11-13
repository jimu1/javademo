package com.example.javademo.healthcheck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.javademo.web.AuditLogger;
import java.util.List;
import org.junit.jupiter.api.Test;

class HealthCheckServiceTest {

    private final AuditLogger audit = new AuditLogger();

    @Test
    void runsConfiguredCommandSuccessfully() {
        HealthCheckProperties properties = new HealthCheckProperties();
        properties.setCommand(List.of("/bin/echo", "ok"));
        HealthResult result = new HealthCheckService(properties, audit, new CommandExecutor()).run();
        assertTrue(result.ok());
        assertEquals("OK", result.status());
        assertEquals(0, result.exitCode());
        assertEquals("ok", result.output());
    }

    @Test
    void reportsNonZeroExitAsFail() {
        HealthCheckProperties properties = new HealthCheckProperties();
        properties.setCommand(List.of("/usr/bin/false"));
        HealthResult result = new HealthCheckService(properties, audit, new CommandExecutor()).run();
        assertFalse(result.ok());
        assertEquals("FAIL", result.status());
        assertEquals(1, result.exitCode());
    }

    @Test
    void reportsMissingCommandAsConfigError() {
        HealthCheckProperties properties = new HealthCheckProperties();
        properties.setCommand(List.of());
        HealthResult result = new HealthCheckService(properties, audit, new CommandExecutor()).run();
        assertEquals("CONFIG_ERROR", result.status());
        assertFalse(result.ok());
    }

    @Test
    void reportsTimeoutAndKillsTheProcess() {
        HealthCheckProperties properties = new HealthCheckProperties();
        properties.setCommand(List.of("/bin/sleep", "5"));
        properties.setTimeoutMs(200);
        HealthResult result = new HealthCheckService(properties, audit, new CommandExecutor()).run();
        assertEquals("TIMEOUT", result.status());
        assertFalse(result.ok());
    }
}
