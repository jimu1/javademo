package com.example.javademo.partnerinfo;

/**
 * Query result item. Only the fields the API is allowed to expose are returned;
 * internal storage details such as the row id stay server-side.
 */
public record PartnerSummary(String code, String name, PartnerStatus status, long createdAt) {

    static PartnerSummary from(PartnerInfo partner) {
        return new PartnerSummary(partner.code(), partner.name(), partner.status(), partner.createdAt());
    }
}
