package com.example.javademo.diagnosis;

import com.example.javademo.web.AuditLogger;
import java.util.List;
import org.springframework.stereotype.Service;

/** Admin maintenance of partners: create/read/update/delete, with validation. */
@Service
public class PartnerService {

    private final PartnerRepository repository;
    private final DiagnosisProperties properties;
    private final AuditLogger audit;

    public PartnerService(PartnerRepository repository, DiagnosisProperties properties, AuditLogger audit) {
        this.repository = repository;
        this.properties = properties;
        this.audit = audit;
    }

    public Partner createPartner(String name, String address, Object command) {
        List<String> tokens = PartnerValidator.normalizeCommand(command);
        PartnerValidator.validate(name, address, tokens);
        if (repository.count() >= properties.getMaxPartners()) {
            throw new PartnerValidationException("Partner limit reached (" + properties.getMaxPartners() + ")");
        }
        Partner partner = repository.create(name, address, tokens);
        audit.log("partner.create", partner.name(), "ok");
        return partner;
    }

    public Partner getPartner(long id) {
        return repository.findById(id).orElseThrow(() -> new PartnerNotFoundException(id));
    }

    public List<Partner> listPartners() {
        return repository.list();
    }

    public Partner updatePartner(long id, String name, String address, Object command) {
        List<String> tokens = PartnerValidator.normalizeCommand(command);
        PartnerValidator.validate(name, address, tokens);
        Partner partner = repository.update(id, name, address, tokens);
        audit.log("partner.update", partner.name(), "ok");
        return partner;
    }

    public void deletePartner(long id) {
        if (!repository.delete(id)) {
            throw new PartnerNotFoundException(id);
        }
        audit.log("partner.delete", "id=" + id, "ok");
    }
}
