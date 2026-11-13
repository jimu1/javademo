package com.example.javademo.proxy;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Resource proxy API. Callers authenticate with the independent proxy API key
 * and receive the upstream body only when its media type is allow-listed.
 */
@RestController
@RequestMapping("/api/proxy")
public class ResourceProxyController {

    private final ResourceProxyService service;

    public ResourceProxyController(ResourceProxyService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<byte[]> proxy(@RequestParam("url") String url) {
        ProxyResource resource = service.fetch(url);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resource.contentType()))
                .contentLength(resource.size())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store")
                .body(resource.body());
    }
}
