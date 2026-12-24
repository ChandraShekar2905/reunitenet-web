package com.reunitenet.web;

import com.reunitenet.service.FamilyEmailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class FamilyEmailController {
    private final FamilyEmailService emails;

    public FamilyEmailController(FamilyEmailService emails) { this.emails = emails; }

    @GetMapping("/api/cases/{caseId}/emails")
    public List<FamilyEmailView> forCase(@PathVariable String caseId) {
        return emails.forCase(caseId).stream().map(FamilyEmailView::of).toList();
    }
}
