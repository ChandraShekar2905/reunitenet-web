package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;

import java.util.HashSet;
import java.util.Set;

/** Concrete strategy: compares where the person was last seen with where they were found. */
public class LocationStrategy implements MatchingStrategyAPI {
    private static final Set<String> GENERIC = Set.of("district", "area", "near", "the", "of", "zone",
            "road", "street", "st", "ave", "avenue", "city", "town", "north", "south", "east", "west");

    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        String a = r.profile().getLastKnownLocation(), b = s.profile().getLastKnownLocation();
        if (a.isBlank() || b.isBlank()) return 0.3;                       // unknown: weak neutral
        if (a.equalsIgnoreCase(b)) return 1.0;
        Set<String> ta = TextUtils.tokenize(a, GENERIC), tb = TextUtils.tokenize(b, GENERIC);
        Set<String> common = new HashSet<>(ta); common.retainAll(tb);
        if (common.isEmpty()) return 0.0;
        Set<String> union = new HashSet<>(ta); union.addAll(tb);
        return 0.5 + 0.4 * common.size() / union.size();                // same neighbourhood
    }

    @Override public String getName() { return "Location"; }
}
