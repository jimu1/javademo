package com.example.javademo.diagnosis;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "partner.diagnosis")
public class DiagnosisProperties {

    /** Hard bound for one diagnosis command, so a hang cannot block forever. */
    private long timeoutMs = 5000;
    /** Bound on raw command output captured before truncation. */
    private int maxOutputBytes = 4096;
    /** Bound on the stored output summary. */
    private int maxSummaryChars = 300;
    /** Ceiling on the number of partners kept in memory. */
    private int maxPartners = 1000;
    /** Bound on a legacy config import payload. */
    private int importMaxBytes = 256 * 1024;

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public int getMaxOutputBytes() {
        return maxOutputBytes;
    }

    public void setMaxOutputBytes(int maxOutputBytes) {
        this.maxOutputBytes = maxOutputBytes;
    }

    public int getMaxSummaryChars() {
        return maxSummaryChars;
    }

    public void setMaxSummaryChars(int maxSummaryChars) {
        this.maxSummaryChars = maxSummaryChars;
    }

    public int getMaxPartners() {
        return maxPartners;
    }

    public void setMaxPartners(int maxPartners) {
        this.maxPartners = maxPartners;
    }

    public int getImportMaxBytes() {
        return importMaxBytes;
    }

    public void setImportMaxBytes(int importMaxBytes) {
        this.importMaxBytes = importMaxBytes;
    }
}
