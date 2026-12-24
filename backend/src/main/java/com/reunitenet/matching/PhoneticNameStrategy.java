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
        boolean first = soundsAlike(a.getFirstName(), b.getFirstName());
        boolean last  = soundsAlike(a.getLastName(), b.getLastName());
        if (first && last) return 0.95;      // "Mohammad Rahman" ~ "Muhammed Rahman"
        if (first)         return 0.70;
        if (last)          return 0.40;      // same family name only
        return 0.0;
    }

    /**
     * Soundex only covers A-Z, so a name in another script gets an empty code. An empty code says nothing about
     * the sound and never matches; such names count as alike only when they are written the same.
     */
    private static boolean soundsAlike(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        if (a.equalsIgnoreCase(b)) return true;
        String code = Soundex.encode(a);
        return !code.isEmpty() && code.equals(Soundex.encode(b));
    }

    @Override public String getName() { return "Phonetic Name"; }
}
