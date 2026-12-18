package com.reunitenet.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A scored candidate for a report, including the per-strategy breakdown ("Why this score?"). */
public record MatchResult(SurvivorRecord survivor, double totalScore, Map<String, Double> breakdown) {

    public MatchResult {
        breakdown = Collections.unmodifiableMap(new LinkedHashMap<>(breakdown));   // keeps strategy order
    }

    public String recordId()  { return survivor.recordId(); }
    public int scorePercent() { return (int) Math.round(totalScore * 100); }
}
