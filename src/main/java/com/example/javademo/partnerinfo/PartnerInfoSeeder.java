package com.example.javademo.partnerinfo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds a small sample registry on startup so the query API is immediately
 * usable. Idempotent: it only runs when the store is empty.
 */
@Component
public class PartnerInfoSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PartnerInfoSeeder.class);

    private final PartnerInfoRepository repository;
    private final PartnerInfoProperties properties;

    public PartnerInfoSeeder(PartnerInfoRepository repository, PartnerInfoProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!properties.isSeedData() || repository.count() > 0) {
            return;
        }
        repository.save("P0001", "顺丰速运", PartnerStatus.ACTIVE);
        repository.save("P0002", "顺丰同城", PartnerStatus.ACTIVE);
        repository.save("P0003", "丰巢科技", PartnerStatus.DISABLED);
        repository.save("P0004", "顺路快运", PartnerStatus.ACTIVE);
        repository.save("P0005", "极兔快递", PartnerStatus.DISABLED);
        log.info("Seeded {} sample partners for the partner info query API", repository.count());
    }
}
