package com.example.javademo.partner;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Preview endpoint for the historical partner order integration. The body is
 * received as raw JSON and parsed with Fastjson so behaviour matches the
 * partner's production environment.
 */
@RestController
@RequestMapping("/partner/orders")
public class PartnerOrderController {

    private final PartnerOrderPreviewService previewService;

    public PartnerOrderController(PartnerOrderPreviewService previewService) {
        this.previewService = previewService;
    }

    @PostMapping("/preview")
    public ResponseEntity<OrderPreview> preview(@RequestBody String body) {
        return ResponseEntity.ok(previewService.preview(body));
    }
}
