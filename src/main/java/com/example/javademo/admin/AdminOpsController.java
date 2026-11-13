package com.example.javademo.admin;

import com.example.javademo.fetch.FetchResult;
import com.example.javademo.fetch.UrlFetchService;
import com.example.javademo.healthcheck.HealthCheckService;
import com.example.javademo.healthcheck.HealthResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminOpsController {

    private final UrlFetchService urlFetchService;
    private final HealthCheckService healthCheckService;

    public AdminOpsController(UrlFetchService urlFetchService, HealthCheckService healthCheckService) {
        this.urlFetchService = urlFetchService;
        this.healthCheckService = healthCheckService;
    }

    /**
     * Admin: fetch the given URL and store the body in a local temp file.
     * The URL is user-supplied, so it is SSRF-checked before any connection.
     */
    @PostMapping("/fetch")
    public ResponseEntity<FetchResponse> fetch(@RequestBody FetchRequest request) {
        FetchResult result = urlFetchService.fetchToTempFile(request.url());
        return ResponseEntity.ok(new FetchResponse(result.filePath(), result.size()));
    }

    /** Admin: run the configured health-check command. */
    @GetMapping("/health")
    public HealthResult health() {
        return healthCheckService.run();
    }

    public record FetchRequest(String url) {
    }

    public record FetchResponse(String filePath, long size) {
    }
}
