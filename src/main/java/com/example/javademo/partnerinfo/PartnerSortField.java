package com.example.javademo.partnerinfo;

/**
 * Whitelist of fields the query endpoint is allowed to sort by. Sorting on
 * arbitrary request-provided field names is rejected instead of being honoured,
 * so a caller cannot influence ordering logic beyond the two supported fields.
 */
public enum PartnerSortField {
    NAME("name"),
    CREATED_AT("createdAt");

    private final String wireValue;

    PartnerSortField(String wireValue) {
        this.wireValue = wireValue;
    }

    /** Parses a query parameter case-insensitively; throws {@link PartnerInfoValidationException} if unknown. */
    public static PartnerSortField from(String raw) {
        String value = raw == null ? null : raw.trim();
        for (PartnerSortField field : values()) {
            if (field.wireValue.equalsIgnoreCase(value)) {
                return field;
            }
        }
        throw new PartnerInfoValidationException("sort must be one of [name, createdAt]");
    }
}
