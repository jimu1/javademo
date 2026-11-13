package com.example.javademo.proxy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.javademo.fetch.InvalidUrlException;
import com.example.javademo.fetch.MaxSizeExceededException;
import com.example.javademo.fetch.SsrfBlockedException;
import com.example.javademo.web.AuditLogger;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResourceProxyServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};

    private HttpServer server;
    private ProxyProperties properties;
    private final AuditLogger audit = new AuditLogger();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/image", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, PNG.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(PNG);
            }
        });
        server.createContext("/text", exchange -> {
            byte[] body = "plain".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/chunked-big", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "image/png");
            // 0 => chunked response without a Content-Length header.
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream os = exchange.getResponseBody()) {
                byte[] chunk = new byte[512];
                for (int i = 0; i < 4; i++) {
                    os.write(chunk);
                }
            }
        });
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "/image");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/loop", exchange -> {
            exchange.getResponseHeaders().add("Location", "/loop");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();

        properties = new ProxyProperties();
        // Test-only: allow loopback/http so the happy path can run locally.
        properties.setAllowPrivateAddresses(true);
        properties.setRequireHttps(false);
        properties.setMaxBytes(1024);
        properties.setAllowedContentTypes(List.of("image/png"));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private ResourceProxyService service() {
        return new ResourceProxyService(properties, audit);
    }

    @Test
    void proxiesAllowedResource() {
        ProxyResource resource = service().fetch(base() + "/image");
        assertEquals("image/png", resource.contentType());
        assertArrayEquals(PNG, resource.body());
    }

    @Test
    void rejectsContentTypeOutsideAllowlist() {
        assertThrows(UnsupportedProxyTypeException.class, () -> service().fetch(base() + "/text"));
    }

    @Test
    void enforcesMaxSizeOnChunkedBody() {
        properties.setMaxBytes(512);
        assertThrows(MaxSizeExceededException.class, () -> service().fetch(base() + "/chunked-big"));
    }

    @Test
    void followsRedirectAfterRevalidation() {
        ProxyResource resource = service().fetch(base() + "/redirect");
        assertArrayEquals(PNG, resource.body());
    }

    @Test
    void abortsRedirectLoops() {
        assertThrows(ProxyUpstreamException.class, () -> service().fetch(base() + "/loop"));
    }

    @Test
    void rejectsNonHttpScheme() {
        assertThrows(InvalidUrlException.class, () -> service().fetch("file:///etc/passwd"));
    }

    @Test
    void requiresHttpsByDefault() {
        properties.setRequireHttps(true);
        assertThrows(InvalidUrlException.class, () -> service().fetch(base() + "/image"));
    }

    @Test
    void blocksSsrfWhenPrivateAddressesNotAllowed() {
        properties.setAllowPrivateAddresses(false);
        assertThrows(SsrfBlockedException.class, () -> service().fetch(base() + "/image"));
    }
}
