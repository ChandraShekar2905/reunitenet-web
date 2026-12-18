package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

/** Concrete strategy: ages in disasters are estimates, so closeness within a tolerance counts. */
public class AgeRangeStrategy implements MatchingStrategyAPI {
    private final int tolerance;

    public AgeRangeStrategy(int tolerance) { this.tolerance = tolerance; }

    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        int a = r.profile().getApproxAge(), b = s.profile().getApproxAge();
        if (a < 0 || b < 0) return 0.5;                        // unknown age: neutral
        int diff = Math.abs(a - b);
        return Math.max(0.0, 1.0 - (double) diff / (tolerance + 1));
    }

    @Override public String getName() { return "Age Range (\u00B1" + tolerance + ")"; }
}
