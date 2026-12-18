package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Strategy pattern, and the Composite pattern's Component: scores one aspect of a possible match.
 * A composite of strategies is itself a MatchingStrategyAPI.
 */
public interface MatchingStrategyAPI {
    /** 0.0 .. 1.0 */
    double score(MissingPersonReport report, SurvivorRecord survivor);

    String getName();

    /** Per-part scores. A single strategy reports itself; a composite overrides this to report each child. */
    default Map<String, Double> getBreakdown(MissingPersonReport report, SurvivorRecord survivor) {
        Map<String, Double> one = new LinkedHashMap<>();
        one.put(getName(), score(report, survivor));
        return one;
    }
}
