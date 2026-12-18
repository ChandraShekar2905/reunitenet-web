package com.reunitenet.matching;

import com.reunitenet.model.MatchResult;

import java.util.List;

/**
 * Result of a place-based search: the matches, the scope they came from, and every step the search took.
 * widened is true when the search had to look beyond the region where the person was last seen.
 */
public record SearchOutcome(List<MatchResult> results, String scopeLabel, List<Step> steps,
                            boolean widened, SearchMode mode) {

    /** One scope that was searched, e.g. "Texas Gulf Coast: 1 candidate, best 41%". */
    public record Step(String scope, int candidates, double bestScore) { }

    public SearchOutcome {
        results = List.copyOf(results);
        steps = List.copyOf(steps);
    }
}
