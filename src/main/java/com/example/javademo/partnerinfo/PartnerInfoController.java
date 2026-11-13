package com.example.javademo.partnerinfo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only query API for the partner registry. Lives under /admin so it is
 * covered by the X-Admin-Token filter like every other admin endpoint.
 */
@RestController
@RequestMapping("/admin/partner-info")
public class PartnerInfoController {

    private final PartnerInfoService service;

    public PartnerInfoController(PartnerInfoService service) {
        this.service = service;
    }

    @GetMapping
    public PartnerPage query(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String status,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(defaultValue = "createdAt") String sort,
                             @RequestParam(defaultValue = "asc") String order) {
        return service.query(keyword, status, page, size, sort, order);
    }
}
