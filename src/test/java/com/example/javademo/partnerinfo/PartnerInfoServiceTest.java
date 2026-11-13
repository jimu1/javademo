package com.example.javademo.partnerinfo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.javademo.web.AuditLogger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PartnerInfoServiceTest {

    private final PartnerInfoRepository repository = new PartnerInfoRepository();
    private final PartnerInfoService service = new PartnerInfoService(repository, new PartnerInfoProperties(),
            new AuditLogger());

    @BeforeEach
    void setUp() {
        repository.save("P0001", "顺丰速运", PartnerStatus.ACTIVE);
        repository.save("P0002", "顺丰同城", PartnerStatus.ACTIVE);
        repository.save("P0003", "丰巢科技", PartnerStatus.DISABLED);
        repository.save("P0004", "顺路快运", PartnerStatus.ACTIVE);
        repository.save("P0005", "极兔快递", PartnerStatus.DISABLED);
    }

    @Test
    void returnsAllMatchesOnFirstPage() {
        PartnerPage page = service.query(null, null, 1, 20, "createdAt", "asc");
        assertEquals(5, page.total());
        assertEquals(1, page.page());
        assertEquals(20, page.size());
        assertEquals(5, page.items().size());
        assertEquals("P0001", page.items().get(0).code());
    }

    @Test
    void paginatesAcrossResults() {
        PartnerPage first = service.query(null, null, 1, 2, "createdAt", "asc");
        assertEquals(2, first.items().size());
        assertEquals("P0001", first.items().get(0).code());
        assertEquals("P0002", first.items().get(1).code());

        PartnerPage second = service.query(null, null, 2, 2, "createdAt", "asc");
        assertEquals(2, second.items().size());
        assertEquals("P0003", second.items().get(0).code());

        PartnerPage last = service.query(null, null, 3, 2, "createdAt", "asc");
        assertEquals(1, last.items().size());
        assertEquals("P0005", last.items().get(0).code());
    }

    @Test
    void filtersByKeywordAndStatus() {
        PartnerPage byKeyword = service.query("顺", null, 1, 20, "createdAt", "asc");
        assertEquals(3, byKeyword.total());
        assertEquals(3, byKeyword.items().size());

        PartnerPage byStatus = service.query(null, "active", 1, 20, "createdAt", "asc");
        assertEquals(3, byStatus.total());

        PartnerPage combined = service.query("顺", "disabled", 1, 20, "createdAt", "asc");
        assertEquals(0, combined.total());
    }

    @Test
    void keywordIsCaseInsensitive() {
        repository.save("P0006", "Sf-Express", PartnerStatus.ACTIVE);
        PartnerPage page = service.query("SF", null, 1, 20, "createdAt", "asc");
        assertEquals(1, page.total());
        assertEquals("Sf-Express", page.items().get(0).name());
    }

    @Test
    void sortsByNameInBothDirections() {
        List<String> asc = service.query(null, null, 1, 20, "name", "asc").items().stream()
                .map(PartnerSummary::name).toList();
        List<String> desc = service.query(null, null, 1, 20, "name", "desc").items().stream()
                .map(PartnerSummary::name).toList();
        assertEquals(asc.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), asc);
        List<String> expectedDesc = new ArrayList<>(asc);
        Collections.reverse(expectedDesc);
        assertEquals(expectedDesc, desc);
    }

    @Test
    void defaultsToCreatedAtAscending() {
        List<PartnerSummary> items = service.query(null, null, 1, 20, "createdAt", "asc").items();
        assertEquals("P0001", items.get(0).code());
        assertEquals("P0005", items.get(4).code());
    }

    @Test
    void rejectsInvalidPaging() {
        assertThrows(PartnerInfoValidationException.class, () -> service.query(null, null, 0, 20, "createdAt", "asc"));
        assertThrows(PartnerInfoValidationException.class, () -> service.query(null, null, 1, 0, "createdAt", "asc"));
        assertThrows(PartnerInfoValidationException.class,
                () -> service.query(null, null, 1, 101, "createdAt", "asc"));
    }

    @Test
    void rejectsUnknownFilterOrSortValues() {
        assertThrows(PartnerInfoValidationException.class,
                () -> service.query(null, "bogus", 1, 20, "createdAt", "asc"));
        assertThrows(PartnerInfoValidationException.class,
                () -> service.query(null, null, 1, 20, "bogus", "asc"));
        assertThrows(PartnerInfoValidationException.class,
                () -> service.query(null, null, 1, 20, "createdAt", "sideways"));
    }

    @Test
    void rejectsOverlongKeyword() {
        String keyword = "x".repeat(101);
        assertThrows(PartnerInfoValidationException.class,
                () -> service.query(keyword, null, 1, 20, "createdAt", "asc"));
    }

    @Test
    void exposesOnlyTheAllowedFields() {
        PartnerSummary item = service.query(null, null, 1, 20, "createdAt", "asc").items().get(0);
        assertEquals("P0001", item.code());
        assertEquals("顺丰速运", item.name());
        assertEquals(PartnerStatus.ACTIVE, item.status());
    }
}
