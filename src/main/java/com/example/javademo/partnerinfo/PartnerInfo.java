package com.example.javademo.partnerinfo;

/** An entry in the in-memory partner registry. */
public record PartnerInfo(long id, String code, String name, PartnerStatus status, long createdAt) {
}
