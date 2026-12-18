package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

/**
 * Concrete strategy: a small boost when the incident tags agree.
 * Tags are often unknown (null) or wrong, so a mismatch lowers the score only slightly and never excludes anyone.
 */
public class IncidentStrategy implements MatchingStrategyAPI {
    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        String a = r.incidentId(), b = s.incidentId();
        if (a == null || b == null) return 0.6;
        return a.equals(b) ? 1.0 : 0.4;
    }

    @Override public String getName() { return "Incident tag"; }
}
