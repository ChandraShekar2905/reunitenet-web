package com.reunitenet.web;

import com.reunitenet.service.AuditService;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuditController {
    private final AuditService audit;

    public AuditController(AuditService audit) { this.audit = audit; }

    /** GET /api/audit?page=0 */
    @GetMapping("/api/audit")
    public AuditPageResponse page(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return AuditPageResponse.of(audit.page(page));
    }
}
