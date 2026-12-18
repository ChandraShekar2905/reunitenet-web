package com.reunitenet.web;

import com.reunitenet.matching.SearchOutcome;
import com.reunitenet.service.CaseSearch;

import java.util.List;

/** What a search found, where it looked (each widening step), and the case's status afterwards. */
public record SearchResponse(String caseId, String status, String mode, String modeLabel, String scopeLabel,
                             boolean widened, List<SearchOutcome.Step> steps, List<CandidateView> candidates) {

    static SearchResponse of(CaseSearch s) {
        SearchOutcome o = s.outcome();
        return new SearchResponse(s.reunificationCase().getCaseId(), s.reunificationCase().getStatus().name(),
                o.mode().name(), o.mode().getLabel(), o.scopeLabel(), o.widened(), o.steps(),
                o.results().stream().map(CandidateView::of).toList());
    }
}
