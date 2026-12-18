package com.reunitenet.web;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.service.CaseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final CaseService cases;

    public ReportController(CaseService cases) { this.cases = cases; }

    /** Files a report and opens its case: 201 Created, Location: /api/cases/CASE-n. */
    @PostMapping
    public ResponseEntity<CaseResponse> file(@Valid @RequestBody FileReportRequest r) {
        PersonProfile profile = new PersonProfile.Builder(r.fullName())
                .approxAge(r.age() == null ? -1 : r.age())
                .gender(Gender.fromCode(r.gender()))
                .lastKnownLocation(r.lastKnownLocation())
                .physicalDescription(r.description())
                .build();
        var c = cases.fileReport(profile, r.reporterName(), r.reporterPhone(), r.reporterEmail(), r.relationship(),
                r.lastSeenRegionId(), r.incidentId());
        return ResponseEntity.created(URI.create("/api/cases/" + c.getCaseId())).body(CaseResponse.of(c));
    }
}
