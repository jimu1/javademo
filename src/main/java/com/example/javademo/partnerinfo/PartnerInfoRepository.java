package com.example.javademo.partnerinfo;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * In-memory registry of partner info, mirroring {@code PartnerRepository}: a
 * concurrent map keyed by an auto-increment id. Mutations take a single lock so
 * the duplicate-code check stays correct for this demo store.
 */
@Component
public class PartnerInfoRepository {

    private final ConcurrentMap<Long, PartnerInfo> partners = new ConcurrentHashMap<>();
    private final AtomicLong partnerId = new AtomicLong(1);

    public PartnerInfo save(String code, String name, PartnerStatus status) {
        synchronized (this) {
            String trimmedCode = code == null ? "" : code.trim();
            String trimmedName = name == null ? "" : name.trim();
            if (trimmedCode.isEmpty()) {
                throw new PartnerInfoValidationException("code is required");
            }
            if (trimmedName.isEmpty()) {
                throw new PartnerInfoValidationException("name is required");
            }
            if (status == null) {
                throw new PartnerInfoValidationException("status is required");
            }
            boolean duplicate = partners.values().stream().anyMatch(p -> p.code().equals(trimmedCode));
            if (duplicate) {
                throw new PartnerInfoValidationException("code already exists: " + trimmedCode);
            }
            long id = partnerId.getAndIncrement();
            PartnerInfo partner = new PartnerInfo(id, trimmedCode, trimmedName, status, System.currentTimeMillis());
            partners.put(id, partner);
            return partner;
        }
    }

    public int count() {
        return partners.size();
    }

    /**
     * Returns partners whose name contains {@code keyword} (case-insensitive)
     * and whose status equals {@code status} (null matches all), sorted by
     * {@code sort} with id as a stable tiebreaker, reversed when
     * {@code descending}. Matching and comparison happen in memory, so this is
     * intentionally bounded by the store's size (a demo registry).
     */
    public List<PartnerInfo> query(String keyword, PartnerStatus status, PartnerSortField sort, boolean descending) {
        String needle = keyword == null ? null : keyword.toLowerCase(Locale.ROOT);
        Comparator<PartnerInfo> comparator = switch (sort) {
            case NAME -> Comparator.comparing(PartnerInfo::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparingLong(PartnerInfo::id);
            case CREATED_AT -> Comparator.comparingLong(PartnerInfo::createdAt)
                    .thenComparingLong(PartnerInfo::id);
        };
        if (descending) {
            comparator = comparator.reversed();
        }
        return partners.values().stream()
                .filter(p -> status == null || p.status() == status)
                .filter(p -> needle == null || p.name().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(comparator)
                .toList();
    }
}
