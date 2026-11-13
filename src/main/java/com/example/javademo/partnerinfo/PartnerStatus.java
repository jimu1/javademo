package com.example.javademo.partnerinfo;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Lifecycle status of a partner in the registry. Serialized to lowercase in API
 * responses and parsed case-insensitively from query parameters.
 */
public enum PartnerStatus {
    ACTIVE("active"),
    DISABLED("disabled");

    private final String wireValue;

    PartnerStatus(String wireValue) {
        this.wireValue = wireValue;
    }

    @JsonValue
    public String wireValue() {
        return wireValue;
    }

    /**
     * Parses a query parameter case-insensitively. Throws
     * {@link PartnerInfoValidationException} for unknown values so callers can
     * map it to a 400 response.
     */
    public static PartnerStatus from(String raw) {
        String value = raw == null ? null : raw.trim();
        for (PartnerStatus status : values()) {
            if (status.wireValue.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new PartnerInfoValidationException("status must be one of [active, disabled]");
    }
}
