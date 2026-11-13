package com.example.javademo.proxy;

import com.example.javademo.fetch.InvalidUrlException;
import com.example.javademo.fetch.MaxSizeExceededException;
import com.example.javademo.fetch.SsrfBlockedException;
import com.example.javademo.fetch.UrlValidation;
import com.example.javademo.web.AuditLogger;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

/**
 * Fetches a caller-supplied resource and returns it as a bounded byte array.
 *
 * <p>The target is scheme-checked, resolved and checked against the SSRF
 * blocklist before every connection, including each redirect hop. The response
 * must match the configured media-type allowlist and stay within the size
 * limit, so the proxy cannot be used to stream arbitrary content or exhaust
 * memory. Error messages use the host only, never the full URL with its query
 * string, so upstream tokens cannot leak through the error body.
 */
@Service
public class ResourceProxyService {

    private static final String OPERATOR = "api-client";

    private final ProxyProperties properties;
    private final AuditLogger audit;
    private final HttpClient httpClient;

    public ResourceProxyService(ProxyProperties properties, AuditLogger audit) {
        this.properties = properties;
        this.audit = audit;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public ProxyResource fetch(String rawUrl) {
        URI uri = parse(rawUrl);
        checkAddress(uri);
        audit.log("proxy", uri.getHost(), "start", OPERATOR);

        HttpResponse<InputStream> response = sendUntilFinal(uri);
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            closeQuietly(response);
            audit.log("proxy", uri.getHost(), "upstream_" + status, OPERATOR);
            throw new ProxyUpstreamException("Upstream returned HTTP " + status);
        }

        String contentType = normalizeContentType(response);
        if (!isAllowed(contentType)) {
            closeQuietly(response);
            audit.log("proxy", uri.getHost(), "content_type_blocked", OPERATOR);
            throw new UnsupportedProxyTypeException("Upstream content type is not allowed");
        }

        long declared = response.headers().firstValueAsLong("Content-Length").orElse(-1);
        if (declared > properties.getMaxBytes()) {
            closeQuietly(response);
            audit.log("proxy", uri.getHost(), "size_exceeded", OPERATOR);
            throw new MaxSizeExceededException(
                    "Response exceeds max size " + properties.getMaxBytes() + " bytes");
        }

        try (InputStream in = response.body()) {
            byte[] body = readBounded(in);
            audit.log("proxy", uri.getHost(), "ok", OPERATOR);
            return new ProxyResource(contentType, body);
        } catch (MaxSizeExceededException e) {
            audit.log("proxy", uri.getHost(), "size_exceeded", OPERATOR);
            throw e;
        } catch (IOException e) {
            throw new ProxyUpstreamException("Failed to read upstream response", e);
        }
    }

    private URI parse(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidUrlException("url must not be blank");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new InvalidUrlException("Invalid URL");
        }
        validateScheme(uri);
        if (uri.getUserInfo() != null) {
            throw new InvalidUrlException("URL must not contain user info");
        }
        return uri;
    }

    /** Enforces https (by default) or the shared http/https allowlist. */
    private void validateScheme(URI uri) {
        String scheme = uri.getScheme();
        if (properties.isRequireHttps()) {
            if (scheme == null || !scheme.equalsIgnoreCase("https")) {
                throw new InvalidUrlException("URL scheme must be https");
            }
        } else {
            UrlValidation.validateScheme(scheme);
        }
    }

    private void checkAddress(URI uri) {
        try {
            UrlValidation.resolveAndCheck(uri, properties.isAllowPrivateAddresses());
        } catch (SsrfBlockedException e) {
            audit.log("proxy", uri.getHost(), "ssrf_blocked", OPERATOR);
            throw e;
        }
    }

    /**
     * Sends the request and follows redirects manually, re-validating scheme
     * and address on every hop so a redirect cannot reach a blocked target.
     */
    private HttpResponse<InputStream> sendUntilFinal(URI start) {
        URI current = start;
        for (int hops = 0; ; hops++) {
            HttpRequest request = HttpRequest.newBuilder(current)
                    .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                    .GET()
                    .build();
            HttpResponse<InputStream> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            } catch (IOException e) {
                throw new ProxyUpstreamException("Request to upstream failed", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ProxyUpstreamException("Request to upstream was interrupted", e);
            }
            int code = response.statusCode();
            if (code < 300 || code >= 400) {
                return response;
            }
            closeQuietly(response);
            if (hops >= properties.getMaxRedirects()) {
                throw new ProxyUpstreamException(
                        "Too many redirects (max " + properties.getMaxRedirects() + ")");
            }
            String location = response.headers().firstValue("Location").orElse(null);
            if (location == null) {
                throw new ProxyUpstreamException("Redirect without Location header");
            }
            URI next = current.resolve(location);
            validateScheme(next);
            checkAddress(next);
            current = next;
        }
    }

    /** Lower-cased {@code type/subtype}, or empty when the header is unusable. */
    private static String normalizeContentType(HttpResponse<InputStream> response) {
        String header = response.headers().firstValue("Content-Type").orElse("");
        try {
            MediaType mediaType = MediaType.parseMediaType(header);
            return (mediaType.getType() + "/" + mediaType.getSubtype()).toLowerCase(Locale.ROOT);
        } catch (InvalidMediaTypeException e) {
            return "";
        }
    }

    private boolean isAllowed(String contentType) {
        return properties.getAllowedContentTypes().stream()
                .anyMatch(allowed -> allowed.equalsIgnoreCase(contentType));
    }

    private byte[] readBounded(InputStream in) throws IOException {
        long max = properties.getMaxBytes();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > max) {
                throw new MaxSizeExceededException("Response exceeds max size " + max + " bytes");
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static void closeQuietly(HttpResponse<InputStream> response) {
        try {
            response.body().close();
        } catch (IOException ignored) {
            // Best effort; nothing to act on.
        }
    }
}
