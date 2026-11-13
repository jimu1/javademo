package com.example.javademo.diagnosis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.javademo.healthcheck.CommandExecutor;
import com.example.javademo.web.AuditLogger;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiagnosisServiceTest {

    private final PartnerRepository repository = new PartnerRepository();
    private final DiagnosisProperties properties = new DiagnosisProperties();
    private final DiagnosisService service =
            new DiagnosisService(repository, properties, new CommandExecutor(), new AuditLogger());

    @Test
    void runsCommandWithAddressSubstituted() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/echo", "{address}"));
        DiagnosisRecord record = service.diagnose(p.id());
        assertEquals("OK", record.status());
        assertEquals(0, record.exitCode());
        assertTrue(record.outputSummary().contains("https://example.com"));
        assertTrue(record.durationMs() >= 0);
        assertEquals(1, repository.listDiagnoses(p.id()).size());
    }

    @Test
    void substitutesOnlyStandalonePlaceholder() {
        List<String> substituted = DiagnosisService.substituteAddress(
                List.of("/bin/echo", "{address}", "pre{address}"), "https://x.com");
        assertEquals(List.of("/bin/echo", "https://x.com", "pre{address}"), substituted);
    }

    @Test
    void recordsTimeoutStatusAndKillsTheCommand() {
        Partner p = repository.create("p1", "https://example.com", List.of("/bin/sleep", "5"));
        properties.setTimeoutMs(200);
        DiagnosisRecord record = service.diagnose(p.id());
        assertEquals("TIMEOUT", record.status());
        assertEquals(-1, record.exitCode());
    }

    @Test
    void recordsConfigErrorForEmptyCommand() {
        Partner p = repository.create("p1", "https://example.com", List.of());
        DiagnosisRecord record = service.diagnose(p.id());
        assertEquals("CONFIG_ERROR", record.status());
    }

    @Test
    void throwsWhenPartnerMissing() {
        assertThrows(PartnerNotFoundException.class, () -> service.diagnose(99));
        assertThrows(PartnerNotFoundException.class, () -> service.listDiagnoses(99));
    }
}
