package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;

/** Concrete strategy: compares names by how they sound (Soundex), tolerant of spelling variants. */
public class PhoneticNameStrategy implements MatchingStrategyAPI {
    @Override
    public double score(MissingPersonReport r, SurvivorRecord s) {
        PersonProfile a = r.profile(), b = s.profile();
        if (a.getFullName().equalsIgnoreCase(b.getFullName())) return 1.0;
        boolean first = Soundex.encode(a.getFirstName()).equals(Soundex.encode(b.getFirstName()));
        boolean last  = !a.getLastName().isEmpty() && !b.getLastName().isEmpty()
                && Soundex.encode(a.getLastName()).equals(Soundex.encode(b.getLastName()));
        if (first && last) return 0.95;      // "Mohammad Rahman" ~ "Muhammed Rahman"
        if (first)         return 0.70;
        if (last)          return 0.40;      // same family name only
        return 0.0;
    }

    @Override public String getName() { return "Phonetic Name"; }
}
