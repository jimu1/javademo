package com.example.javademo.diagnosis;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin API for partner connectivity diagnosis. Every endpoint lives under
 * /admin/partners so it is covered by the {@code X-Admin-Token} filter.
 */
@RestController
@RequestMapping("/admin/partners")
public class PartnerController {

    private final PartnerService partnerService;
    private final DiagnosisService diagnosisService;
    private final PartnerConfigImporter configImporter;

    public PartnerController(PartnerService partnerService, DiagnosisService diagnosisService,
                             PartnerConfigImporter configImporter) {
        this.partnerService = partnerService;
        this.diagnosisService = diagnosisService;
        this.configImporter = configImporter;
    }

    @PostMapping
    public ResponseEntity<Partner> create(@RequestBody PartnerRequest request) {
        return ResponseEntity.ok(partnerService.createPartner(request.name(), request.address(), request.command()));
    }

    @GetMapping
    public List<Partner> list() {
        return partnerService.listPartners();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Partner> get(@PathVariable long id) {
        return ResponseEntity.ok(partnerService.getPartner(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Partner> update(@PathVariable long id, @RequestBody PartnerRequest request) {
        return ResponseEntity.ok(
                partnerService.updatePartner(id, request.name(), request.address(), request.command()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        partnerService.deletePartner(id);
        return ResponseEntity.noContent().build();
    }

    /** Runs one connectivity diagnosis for the partner and returns the recorded result. */
    @PostMapping("/{id}/diagnose")
    public ResponseEntity<DiagnosisRecord> diagnose(@PathVariable long id) {
        return ResponseEntity.ok(diagnosisService.diagnose(id));
    }

    @GetMapping("/{id}/diagnoses")
    public List<DiagnosisRecord> diagnoses(@PathVariable long id) {
        return diagnosisService.listDiagnoses(id);
    }

    /** Imports config JSON exported from the legacy (Fastjson-based) system. */
    @PostMapping("/import")
    public ResponseEntity<ImportResult> importConfig(@RequestBody String body) {
        return ResponseEntity.ok(configImporter.importConfig(body));
    }
}
