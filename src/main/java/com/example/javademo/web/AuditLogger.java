package com.example.javademo.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Audit trail for protected operations. Never logs tokens or full fetched
 * content. Admin endpoints use the "admin" operator; the resource proxy logs
 * its authenticated API clients as "api-client".
 */
@Component
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger("ADMIN.AUDIT");

    public void log(String action, String target, String outcome) {
        log(action, target, outcome, "admin");
    }

    public void log(String action, String target, String outcome, String operator) {
        log.info("action={} target={} outcome={} operator={}", action, target, outcome, operator);
    }
}
