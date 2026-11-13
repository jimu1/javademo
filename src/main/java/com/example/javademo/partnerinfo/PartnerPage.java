package com.example.javademo.partnerinfo;

import java.util.List;

/** Paged query response: total matching count plus the requested slice. */
public record PartnerPage(long total, int page, int size, List<PartnerSummary> items) {
}
