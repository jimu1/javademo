package com.example.javademo.partnerinfo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PartnerInfoRepositoryTest {

    private final PartnerInfoRepository repository = new PartnerInfoRepository();

    @Test
    void savesAndCounts() {
        assertEquals(0, repository.count());
        repository.save("P0001", "顺丰速运", PartnerStatus.ACTIVE);
        assertEquals(1, repository.count());
    }

    @Test
    void rejectsDuplicateCode() {
        repository.save("P0001", "顺丰速运", PartnerStatus.ACTIVE);
        assertThrows(PartnerInfoValidationException.class,
                () -> repository.save("P0001", "另一家", PartnerStatus.DISABLED));
    }

    @Test
    void rejectsBlankCodeOrName() {
        assertThrows(PartnerInfoValidationException.class, () -> repository.save("  ", "顺丰速运", PartnerStatus.ACTIVE));
        assertThrows(PartnerInfoValidationException.class, () -> repository.save("P0001", "  ", PartnerStatus.ACTIVE));
        assertThrows(PartnerInfoValidationException.class, () -> repository.save("P0001", "顺丰速运", null));
    }

    @Test
    void filtersByNameKeywordCaseInsensitively() {
        seed();
        repository.save("P0006", "Sf-Express", PartnerStatus.ACTIVE);

        assertEquals(3, repository.query("顺", null, PartnerSortField.CREATED_AT, false).size());
        assertEquals(1, repository.query("SF", null, PartnerSortField.CREATED_AT, false).size());
        assertEquals(1, repository.query("sf", null, PartnerSortField.CREATED_AT, false).size());
        assertTrue(repository.query("不存在的关键词", null, PartnerSortField.CREATED_AT, false).isEmpty());
    }

    @Test
    void filtersByStatus() {
        seed();
        List<PartnerInfo> active = repository.query(null, PartnerStatus.ACTIVE, PartnerSortField.CREATED_AT, false);
        assertEquals(3, active.size());
        assertTrue(active.stream().allMatch(p -> p.status() == PartnerStatus.ACTIVE));

        List<PartnerInfo> disabled = repository.query(null, PartnerStatus.DISABLED, PartnerSortField.CREATED_AT, false);
        assertEquals(2, disabled.size());
        assertTrue(disabled.stream().allMatch(p -> p.status() == PartnerStatus.DISABLED));
    }

    @Test
    void sortsByNameStably() {
        seed();
        List<PartnerInfo> byName = repository.query(null, null, PartnerSortField.NAME, false);
        List<String> names = byName.stream().map(PartnerInfo::name).toList();
        assertEquals(names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), names);
        // Descending is the exact reverse of ascending for a stable sort.
        List<PartnerInfo> desc = repository.query(null, null, PartnerSortField.NAME, true);
        assertEquals(names.stream().sorted(String.CASE_INSENSITIVE_ORDER.reversed()).toList(),
                desc.stream().map(PartnerInfo::name).toList());
    }

    @Test
    void sortsByCreatedAtUsingIdAsTiebreaker() {
        seed();
        List<PartnerInfo> byCreatedAt = repository.query(null, null, PartnerSortField.CREATED_AT, false);
        assertEquals(5, byCreatedAt.size());
        assertEquals("P0001", byCreatedAt.get(0).code());
        assertEquals("P0005", byCreatedAt.get(4).code());
    }

    private void seed() {
        repository.save("P0001", "顺丰速运", PartnerStatus.ACTIVE);
        repository.save("P0002", "顺丰同城", PartnerStatus.ACTIVE);
        repository.save("P0003", "丰巢科技", PartnerStatus.DISABLED);
        repository.save("P0004", "顺路快运", PartnerStatus.ACTIVE);
        repository.save("P0005", "极兔快递", PartnerStatus.DISABLED);
    }
}
