package com.reunitenet.matching;

import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

import java.util.Comparator;
import java.util.List;

/**
 * Template Method pattern: the fixed skeleton of every search; subclasses customise the steps.
 * Pipelines are stateless Spring beans: the candidates to score are passed in, so one shared
 * instance serves every request.
 */
public abstract class AbstractMatchingPipeline {
    protected static final int MAX_RESULTS = 8;

    /** Template method: the fixed skeleton of every search. */
    public final List<MatchResult> run(MissingPersonReport report, List<SurvivorRecord> candidates) {
        List<SurvivorRecord> filtered = filterCandidates(report, candidates);   // step 1 (abstract)
        MatchingStrategyAPI strategy = buildStrategy();                        // step 2 (abstract)
        return filtered.stream()                                               // step 3: score
                .map(s -> new MatchResult(s, strategy.score(report, s), strategy.getBreakdown(report, s)))
                .filter(m -> m.totalScore() >= getMinimumScore())              // step 4: rank and trim
                .sorted(Comparator.comparingDouble(MatchResult::totalScore).reversed())
                .limit(MAX_RESULTS)
                .toList();
    }

    protected abstract List<SurvivorRecord> filterCandidates(MissingPersonReport r, List<SurvivorRecord> all);

    protected abstract MatchingStrategyAPI buildStrategy();

    protected double getMinimumScore() { return 0.45; }                        // hook

    public abstract SearchMode getMode();
}
