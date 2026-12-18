package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

import java.util.HashSet;
import java.util.Set;

/** Concrete strategy: how many of the family's description keywords appear in the facility's notes. */
public class DescriptionKeywordStrategy implements MatchingStrategyAPI {
    private static final Set<String> STOP_WORDS = Set.of("a", "an", "the", "and", "with", "on", "of", "in",
            "is", "was", "wearing", "wears", "has", "his", "her", "very", "about", "around", "some", "to",
            "for", "at", "by", "who", "he", "she", "it", "no", "not", "possibly", "maybe", "approx");

    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        Set<String> wanted = TextUtils.tokenize(r.profile().getPhysicalDescription(), STOP_WORDS);
        Set<String> found  = TextUtils.tokenize(s.profile().getPhysicalDescription(), STOP_WORDS);
        if (wanted.isEmpty() || found.isEmpty()) return 0.3;
        Set<String> common = new HashSet<>(wanted); common.retainAll(found);
        return (double) common.size() / wanted.size();
    }

    @Override public String getName() { return "Description"; }
}
