package com.example.javademo.diagnosis;

import com.example.javademo.healthcheck.CommandExecutor;
import com.example.javademo.web.AuditLogger;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Runs a partner's health-check command as a connectivity diagnosis, records the
 * outcome, and serves the recent history. The stored output is only a truncated
 * summary — never the full command output.
 */
@Service
public class DiagnosisService {

    private static final String ADDRESS_PLACEHOLDER = "{address}";

    private final PartnerRepository repository;
    private final DiagnosisProperties properties;
    private final CommandExecutor executor;
    private final AuditLogger audit;

    public DiagnosisService(PartnerRepository repository, DiagnosisProperties properties,
                            CommandExecutor executor, AuditLogger audit) {
        this.repository = repository;
        this.properties = properties;
        this.executor = executor;
        this.audit = audit;
    }

    public DiagnosisRecord diagnose(long partnerId) {
        Partner partner = repository.findById(partnerId)
                .orElseThrow(() -> new PartnerNotFoundException(partnerId));
        List<String> command = substituteAddress(partner.command(), partner.address());

        long start = System.nanoTime();
        CommandExecutor.CommandResult result =
                executor.execute(command, properties.getTimeoutMs(), properties.getMaxOutputBytes());
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        DiagnosisRecord record = repository.addDiagnosis(partnerId, result.status(), result.exitCode(),
                durationMs, summarize(result.output()));
        audit.log("partner.diagnose", partner.name(), result.status());
        return record;
    }

    public List<DiagnosisRecord> listDiagnoses(long partnerId) {
        repository.findById(partnerId).orElseThrow(() -> new PartnerNotFoundException(partnerId));
        return repository.listDiagnoses(partnerId);
    }

    /**
     * Replaces the standalone {@code {address}} argv element with the partner
     * address. Replacement happens at argv-element granularity, so the address
     * cannot smuggle extra arguments or shell syntax into the launch.
     */
    static List<String> substituteAddress(List<String> command, String address) {
        List<String> out = new ArrayList<>(command.size());
        for (String token : command) {
            out.add(token.equals(ADDRESS_PLACEHOLDER) ? address : token);
        }
        return out;
    }

    private String summarize(String output) {
        if (output == null) {
            return "";
        }
        int max = properties.getMaxSummaryChars();
        return output.length() <= max ? output : output.substring(0, max);
    }
}
