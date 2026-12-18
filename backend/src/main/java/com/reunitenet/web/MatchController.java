package com.reunitenet.web;

import com.reunitenet.service.CaseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final CaseService cases;

    public MatchController(CaseService cases) { this.cases = cases; }

    /** Runs the region-widening search for a case and stores the candidates on it. */
    @PostMapping("/search")
    public SearchResponse search(@Valid @RequestBody SearchRequest r) {
        return SearchResponse.of(cases.search(r.caseId(), r.mode()));
    }
}
