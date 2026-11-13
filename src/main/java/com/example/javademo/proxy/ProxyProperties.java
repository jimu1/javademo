package com.example.javademo.proxy;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the outbound resource proxy. The proxy stays disabled until
 * {@code proxy.api-key} is set; there is deliberately no default key.
 */
@ConfigurationProperties(prefix = "proxy")
public class ProxyProperties {

    private String apiKey;
    private long maxBytes = 5 * 1024 * 1024;
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 10000;
    private int maxRedirects = 3;
    private boolean allowPrivateAddresses = false;
    private boolean requireHttps = true;

    /**
     * Upstream media types the proxy may pass through. SVG is intentionally not
     * listed: it can carry script and would execute in the caller's origin.
     */
    private List<String> allowedContentTypes = new ArrayList<>(List.of(
            "image/png", "image/jpeg", "image/gif", "image/webp", "image/avif", "application/pdf"));

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public void setMaxBytes(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public int getMaxRedirects() {
        return maxRedirects;
    }

    public void setMaxRedirects(int maxRedirects) {
        this.maxRedirects = maxRedirects;
    }

    public boolean isAllowPrivateAddresses() {
        return allowPrivateAddresses;
    }

    public void setAllowPrivateAddresses(boolean allowPrivateAddresses) {
        this.allowPrivateAddresses = allowPrivateAddresses;
    }

    public boolean isRequireHttps() {
        return requireHttps;
    }

    public void setRequireHttps(boolean requireHttps) {
        this.requireHttps = requireHttps;
    }

    public List<String> getAllowedContentTypes() {
        return allowedContentTypes;
    }

    public void setAllowedContentTypes(List<String> allowedContentTypes) {
        this.allowedContentTypes = allowedContentTypes;
    }
}
