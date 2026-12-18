package com.reunitenet.web;

import com.reunitenet.casestate.ReunificationCase;

/** One row of the case list. */
public record CaseSummary(String caseId, String fullName, String status, String statusLabel, boolean priority,
                          int candidates, Integer bestScorePercent, boolean awaitingReview) {

    static CaseSummary of(ReunificationCase c) {
        return new CaseSummary(c.getCaseId(), c.getReport().profile().getFullName(), c.getStatus().name(),
                c.getStatus().getLabel(), c.getReport().isPriority(), c.getCandidates().size(),
                c.getCandidates().isEmpty() ? null : c.getCandidates().get(0).scorePercent(), c.isAwaitingReview());
    }
}
