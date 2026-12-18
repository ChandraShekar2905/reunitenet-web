package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

import java.util.LinkedHashMap;
import java.util.Map;

/** Composite pattern: a weighted group of strategies that is itself a MatchingStrategyAPI. */
public class WeightedCompositeStrategy implements MatchingStrategyAPI {
    private final Map<MatchingStrategyAPI, Double> children = new LinkedHashMap<>();

    public WeightedCompositeStrategy add(MatchingStrategyAPI child, double weight) {
        children.put(child, weight);
        return this;                                       // fluent configuration
    }

    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        double total = 0, weightSum = 0;
        for (Map.Entry<MatchingStrategyAPI, Double> e : children.entrySet()) {
            total     += e.getKey().score(r, s) * e.getValue();   // recursive for sub-groups
            weightSum += e.getValue();
        }
        return weightSum == 0 ? 0 : total / weightSum;
    }

    /** Per-child scores, e.g. Phonetic Name 95%, Age 100%, Location 70%. */
    @Override
    public Map<String, Double> getBreakdown(MissingPersonReport r, SurvivorRecord s) {
        Map<String, Double> breakdown = new LinkedHashMap<>();
        children.keySet().forEach(c -> breakdown.put(c.getName(), c.score(r, s)));
        return breakdown;
    }

    @Override public String getName() { return "Combined Match"; }
}
