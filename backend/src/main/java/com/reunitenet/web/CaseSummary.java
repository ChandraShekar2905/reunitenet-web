package com.reunitenet.web;

import com.reunitenet.casestate.ReunificationCase;

import java.time.Instant;

/** One row of the case list. updatedAt is the newest history event: everything that changes a case writes one. */
public record CaseSummary(String caseId, String fullName, String status, String statusLabel, boolean priority,
                          int candidates, Integer bestScorePercent, boolean awaitingReview, Instant updatedAt) {

    static CaseSummary of(ReunificationCase c) {
        return new CaseSummary(c.getCaseId(), c.getReport().profile().getFullName(), c.getStatus().name(),
                c.getStatus().getLabel(), c.getReport().isPriority(), c.getCandidates().size(),
                c.getCandidates().isEmpty() ? null : c.getCandidates().get(0).scorePercent(), c.isAwaitingReview(),
                c.getHistory().isEmpty() ? null : c.getHistory().getLast().at());
    }
}
