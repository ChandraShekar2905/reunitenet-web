package com.reunitenet.web;

import com.reunitenet.casestate.CaseEvent;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.casestate.ReviewRequest;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;

import java.time.Instant;
import java.util.List;

/** One case in full: report, status, candidates, pending review and history. */
public record CaseResponse(String caseId, String status, String statusLabel, boolean active, boolean priority,
                           Report report, List<CandidateView> candidates, String confirmedRecordId,
                           ReviewRequest reviewRequest, List<CaseEvent> history) {

    public record Report(String reportId, String fullName, Integer age, String gender, String lastKnownLocation,
                         String description, String lastSeenRegionId, String incidentId, String reporterName,
                         String reporterPhone, String reporterEmail, String relationship, Instant reportedAt,
                         String siblingOfCaseId) { }

    static CaseResponse of(ReunificationCase c) {
        MissingPersonReport r = c.getReport();
        PersonProfile p = r.profile();
        Report report = new Report(r.reportId(), p.getFullName(), p.getApproxAge() < 0 ? null : p.getApproxAge(),
                p.getGender().name(), p.getLastKnownLocation(), p.getPhysicalDescription(), r.lastSeenRegionId(),
                r.incidentId(), r.reporterName(), r.reporterPhone(), r.reporterEmail(), r.relationship(), r.reportedAt(),
                r.siblingOfCaseId());
        return new CaseResponse(c.getCaseId(), c.getStatus().name(), c.getStatus().getLabel(), c.isActive(),
                r.isPriority(), report, c.getCandidates().stream().map(CandidateView::of).toList(),
                c.getConfirmedMatch() == null ? null : c.getConfirmedMatch().recordId(),
                c.getReviewRequest(), c.getHistory());
    }
}
