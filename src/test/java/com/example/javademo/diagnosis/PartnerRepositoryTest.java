package com.example.javademo.diagnosis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PartnerRepositoryTest {

    private final PartnerRepository repository = new PartnerRepository();

    @Test
    void createFindAndList() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/echo", "hi"));
        assertTrue(repository.findById(p.id()).isPresent());
        assertEquals("p1", repository.findById(p.id()).orElseThrow().name());
        assertEquals(List.of(p.id()), repository.list().stream().map(Partner::id).toList());
    }

    @Test
    void updateKeepsCreationTime() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/echo"));
        Partner updated = repository.update(p.id(), "p2", "https://other.com", List.of("/usr/bin/true"));
        assertEquals("p2", updated.name());
        assertEquals(p.createdAt(), updated.createdAt());
    }

    @Test
    void deleteRemovesPartnerAndHistory() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/echo"));
        repository.addDiagnosis(p.id(), "OK", 0, 5, "out");
        assertTrue(repository.delete(p.id()));
        assertTrue(repository.findById(p.id()).isEmpty());
        assertThrows(PartnerNotFoundException.class, () -> repository.listDiagnoses(p.id()));
    }

    @Test
    void keepsOnlyTheLatestTwentyDiagnoses() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/echo"));
        for (int i = 0; i < 25; i++) {
            repository.addDiagnosis(p.id(), "OK", 0, i, "out-" + i);
        }
        List<DiagnosisRecord> records = repository.listDiagnoses(p.id());
        assertEquals(20, records.size());
        // Newest first: the 25th record is the newest, the 6th is the oldest retained.
        assertEquals(24, records.get(0).durationMs());
        assertEquals(5, records.get(19).durationMs());
        assertFalse(records.stream().anyMatch(r -> r.outputSummary().equals("out-0")));
    }

    @Test
    void throwsWhenPartnerMissing() {
        assertThrows(PartnerNotFoundException.class, () -> repository.listDiagnoses(42));
        assertThrows(PartnerNotFoundException.class, () -> repository.update(42, "x", "https://e.com", List.of("/bin/echo")));
    }
}
