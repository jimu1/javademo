package com.example.javademo.fetch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.javademo.web.AuditLogger;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UrlFetchServiceTest {

    private HttpServer server;
    private FetchProperties properties;
    private AuditLogger audit = new AuditLogger();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hello", exchange -> {
            byte[] body = "hello from test".getBytes();
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "/hello");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/loop", exchange -> {
            exchange.getResponseHeaders().add("Location", "/loop");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();

        properties = new FetchProperties();
        // Test-only: allow loopback so the happy path can run against a local server.
        properties.setAllowPrivateAddresses(true);
        properties.setTempDir(Files.createTempDirectory("javademo-fetch-test").toString());
        properties.setMaxBytes(1024 * 1024);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void fetchesContentAndWritesRandomTempFile() throws IOException {
        UrlFetchService service = new UrlFetchService(properties, audit);
        FetchResult result = service.fetchToTempFile(base() + "/hello");
        assertEquals("hello from test", Files.readString(Path.of(result.filePath())));
        assertTrue(result.filePath().startsWith(properties.getTempDir()));
    }

    @Test
    void followsRedirectAfterRevalidation() throws IOException {
        UrlFetchService service = new UrlFetchService(properties, audit);
        FetchResult result = service.fetchToTempFile(base() + "/redirect");
        assertEquals("hello from test", Files.readString(Path.of(result.filePath())));
    }

    @Test
    void abortsRedirectLoops() {
        UrlFetchService service = new UrlFetchService(properties, audit);
        assertThrows(FetchException.class, () -> service.fetchToTempFile(base() + "/loop"));
    }

    @Test
    void rejectsNonHttpSchemeEvenWhenPrivateAllowed() {
        UrlFetchService service = new UrlFetchService(properties, audit);
        assertThrows(InvalidUrlException.class, () -> service.fetchToTempFile("file:///etc/passwd"));
    }

    @Test
    void blocksSsrfWhenPrivateAddressesNotAllowed() {
        properties.setAllowPrivateAddresses(false);
        UrlFetchService service = new UrlFetchService(properties, audit);
        assertThrows(SsrfBlockedException.class, () -> service.fetchToTempFile(base() + "/hello"));
    }
}
