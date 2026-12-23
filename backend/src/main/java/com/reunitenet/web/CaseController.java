package com.reunitenet.web;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.service.CaseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Reading cases and moving them through their lifecycle. Illegal transitions answer 409 Conflict. */
@RestController
@RequestMapping("/api/cases")
public class CaseController {
    private final CaseService cases;

    public CaseController(CaseService cases) { this.cases = cases; }

    @GetMapping
    public List<CaseSummary> list() {
        return cases.list().stream().map(CaseSummary::of).toList();
    }

    @GetMapping("/{caseId}")
    public CaseResponse get(@PathVariable String caseId) {
        return CaseResponse.of(cases.get(caseId));
    }

    /** Opens a case for a missing sibling from a copy of this case's report: 201 Created, Location: /api/cases/CASE-n. */
    @PostMapping("/{caseId}/siblings")
    public ResponseEntity<CaseResponse> addSibling(@PathVariable String caseId, @Valid @RequestBody SiblingReportRequest r) {
        PersonProfile sibling = new PersonProfile.Builder(r.fullName())
                .approxAge(r.age() == null ? -1 : r.age())
                .gender(Gender.fromCode(r.gender()))
                .physicalDescription(r.description())
                .build();
        var c = cases.fileSiblingReport(caseId, sibling);
        return ResponseEntity.created(URI.create("/api/cases/" + c.getCaseId())).body(CaseResponse.of(c));
    }

    @PostMapping("/{caseId}/confirm")
    public CaseResponse confirm(@PathVariable String caseId, @Valid @RequestBody RecordIdRequest r) {
        return CaseResponse.of(cases.confirm(caseId, r.recordId()));
    }

    @PostMapping("/{caseId}/reject")
    public CaseResponse reject(@PathVariable String caseId) {
        return CaseResponse.of(cases.reject(caseId));
    }

    @PostMapping("/{caseId}/review-request")
    public CaseResponse requestReview(@PathVariable String caseId, @Valid @RequestBody RecordIdRequest r,
                                      Authentication user) {
        return CaseResponse.of(cases.requestReview(caseId, r.recordId(), user.getName()));
    }

    @PostMapping("/{caseId}/reunite")
    public CaseResponse reunite(@PathVariable String caseId) {
        return CaseResponse.of(cases.markReunited(caseId));
    }
}
