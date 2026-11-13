package com.example.javademo.partnerinfo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "partner.info")
public class PartnerInfoProperties {

    /** Upper bound on the page size a query may request. */
    private int maxPageSize = 100;
    /** Upper bound on the keyword length a query may request. */
    private int maxKeywordLength = 100;
    /** Whether to seed sample registry data on startup when the store is empty. */
    private boolean seedData = true;

    public int getMaxPageSize() {
        return maxPageSize;
    }

    public void setMaxPageSize(int maxPageSize) {
        this.maxPageSize = maxPageSize;
    }

    public int getMaxKeywordLength() {
        return maxKeywordLength;
    }

    public void setMaxKeywordLength(int maxKeywordLength) {
        this.maxKeywordLength = maxKeywordLength;
    }

    public boolean isSeedData() {
        return seedData;
    }

    public void setSeedData(boolean seedData) {
        this.seedData = seedData;
    }
}
