package com.example.javademo.fetch;

import com.example.javademo.web.AuditLogger;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.EnumSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Fetches a user-supplied URL and writes the body to a fresh, random-named file
 * in a dedicated temp directory. Every hop is SSRF-checked before connecting.
 */
@Service
public class UrlFetchService {

    private static final Logger log = LoggerFactory.getLogger(UrlFetchService.class);

    private final FetchProperties properties;
    private final AuditLogger audit;
    private final HttpClient httpClient;

    public UrlFetchService(FetchProperties properties, AuditLogger audit) {
        this.properties = properties;
        this.audit = audit;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public FetchResult fetchToTempFile(String rawUrl) {
        URI uri = parse(rawUrl);
        try {
            UrlValidation.resolveAndCheck(uri, properties.isAllowPrivateAddresses());
        } catch (SsrfBlockedException e) {
            audit.log("fetch", uri.getHost(), "ssrf_blocked");
            throw e;
        }
        audit.log("fetch", uri.getHost(), "start");

        HttpResponse<InputStream> response = sendUntilFinal(uri);
        int status = response.statusCode();
        if (status >= 400) {
            closeQuietly(response);
            throw new FetchException("Target returned HTTP " + status);
        }

        Path file = null;
        try {
            file = createTempFile();
            long size = download(response, file);
            audit.log("fetch", uri.getHost(), "ok");
            return new FetchResult(file.toAbsolutePath().toString(), size);
        } catch (MaxSizeExceededException e) {
            closeQuietly(response);
            deleteQuietly(file);
            throw e;
        } catch (IOException e) {
            closeQuietly(response);
            deleteQuietly(file);
            throw new FetchException("Fetch failed for " + uri, e);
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
            throw new InvalidUrlException("Invalid URL: " + rawUrl);
        }
        UrlValidation.validateScheme(uri.getScheme());
        return uri;
    }

    /**
     * Sends the request and manually follows redirects (the JDK client is
     * configured with {@code Redirect.NEVER} precisely so each hop can be
     * re-validated against the SSRF blocklist).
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
                throw new FetchException("Request failed for " + current, e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new FetchException("Request interrupted for " + current, e);
            }
            int code = response.statusCode();
            if (code < 300 || code >= 400) {
                return response;
            }
            closeQuietly(response);
            if (hops >= properties.getMaxRedirects()) {
                throw new FetchException("Too many redirects (max " + properties.getMaxRedirects() + ")");
            }
            String location = response.headers().firstValue("Location").orElse(null);
            if (location == null) {
                throw new FetchException("Redirect without Location header from " + current);
            }
            URI next = current.resolve(location);
            UrlValidation.validateScheme(next.getScheme());
            UrlValidation.resolveAndCheck(next, properties.isAllowPrivateAddresses());
            current = next;
        }
    }

    private Path createTempFile() throws IOException {
        Path dir = Paths.get(properties.getTempDir());
        Files.createDirectories(dir);
        try {
            Files.setPosixFilePermissions(dir,
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                            PosixFilePermission.OWNER_EXECUTE));
        } catch (UnsupportedOperationException e) {
            // Non-POSIX filesystem; rely on the default temp semantics.
        }
        return Files.createTempFile(dir, "fetch-", ".bin");
    }

    private long download(HttpResponse<InputStream> response, Path file) throws IOException {
        long max = properties.getMaxBytes();
        long written = 0;
        try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                written += n;
                if (written > max) {
                    throw new MaxSizeExceededException("Response exceeds max size " + max + " bytes");
                }
                out.write(buf, 0, n);
            }
        }
        return written;
    }

    private static void closeQuietly(HttpResponse<InputStream> response) {
        try {
            response.body().close();
        } catch (IOException ignored) {
            // Best effort; nothing to act on.
        }
    }

    private static void deleteQuietly(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // Best effort; nothing to act on.
            }
        }
    }
}
