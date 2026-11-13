package com.example.javademo.partnerinfo;

import com.example.javademo.web.AuditLogger;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * Query service for the partner registry: validates the caller's parameters,
 * runs the filter/sort against the repository, slices the page, and records an
 * audit trail for the query.
 */
@Service
public class PartnerInfoService {

    private final PartnerInfoRepository repository;
    private final PartnerInfoProperties properties;
    private final AuditLogger audit;

    public PartnerInfoService(PartnerInfoRepository repository, PartnerInfoProperties properties, AuditLogger audit) {
        this.repository = repository;
        this.properties = properties;
        this.audit = audit;
    }

    public PartnerPage query(String keyword, String status, int page, int size, String sort, String order) {
        String normalizedKeyword = normalizeKeyword(keyword);
        PartnerStatus statusFilter = status == null || status.isBlank() ? null : PartnerStatus.from(status);
        PartnerSortField sortField = PartnerSortField.from(sort);
        boolean descending = parseOrder(order);
        validatePaging(page, size);

        List<PartnerInfo> matches = repository.query(normalizedKeyword, statusFilter, sortField, descending);
        List<PartnerSummary> items = matches.stream()
                .skip((long) (page - 1) * size)
                .limit(size)
                .map(PartnerSummary::from)
                .toList();

        audit.log("partnerinfo.query",
                "keyword=" + (normalizedKeyword == null ? "" : normalizedKeyword) + " status=" + status,
                "total=" + matches.size());
        return new PartnerPage(matches.size(), page, size, items);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.length() > properties.getMaxKeywordLength()) {
            throw new PartnerInfoValidationException(
                    "keyword must be at most " + properties.getMaxKeywordLength() + " characters");
        }
        return trimmed;
    }

    private boolean parseOrder(String order) {
        if (order == null || order.isBlank()) {
            return false;
        }
        return switch (order.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> false;
            case "desc" -> true;
            default -> throw new PartnerInfoValidationException("order must be asc or desc");
        };
    }

    private void validatePaging(int page, int size) {
        if (page < 1) {
            throw new PartnerInfoValidationException("page must be >= 1");
        }
        if (size < 1 || size > properties.getMaxPageSize()) {
            throw new PartnerInfoValidationException("size must be between 1 and " + properties.getMaxPageSize());
        }
    }
}
