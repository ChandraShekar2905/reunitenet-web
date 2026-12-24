package com.reunitenet.matching;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.reunitenet.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

/** Strategy and Composite. Ported from legacy MatchingStrategyTest. */
class MatchingStrategyTest {

    @Test
    void phoneticStrategyHandlesSpellingVariants() {
        MatchingStrategyAPI s = new PhoneticNameStrategy();
        assertEquals(1.0, s.score(report("John Smith", 1, "", ""), survivor("john smith", 1, "", "")));
        assertEquals(0.95, s.score(report("Mohammad Rahman", 1, "", ""), survivor("Muhammed Rahman", 1, "", "")));
        assertEquals(0.40, s.score(report("Ahmed Rahman", 1, "", ""), survivor("Yusuf Rahman", 1, "", "")));
        assertEquals(0.0, s.score(report("Lily Chen", 1, "", ""), survivor("Noah Johnson", 1, "", "")));
    }

    /** Soundex only knows A-Z, so these names have no code. Two missing codes must not count as sounding alike. */
    @Test
    void namesWithoutASoundexCodeMatchOnlyWhenWrittenTheSame() {
        MatchingStrategyAPI s = new PhoneticNameStrategy();
        assertEquals(0.0, s.score(report("李 伟", 1, "", ""), survivor("王 芳", 1, "", "")));
        assertEquals(0.0, s.score(report("محمد رحمن", 1, "", ""), survivor("李 伟", 1, "", "")));
        assertEquals(0.0, s.score(report("李伟", 1, "", ""), survivor("王芳", 1, "", "")));
        assertEquals(1.0, s.score(report("李 伟", 1, "", ""), survivor("李 伟", 1, "", "")));
        assertEquals(0.70, s.score(report("李 伟", 1, "", ""), survivor("李 芳", 1, "", "")));
        assertEquals(0.40, s.score(report("محمد رحمن", 1, "", ""), survivor("علي رحمن", 1, "", "")));
    }

    @Test
    void ageStrategyUsesTolerance() {
        MatchingStrategyAPI s = new AgeRangeStrategy(2);
        assertEquals(1.0, s.score(report("A", 10, "", ""), survivor("B", 10, "", "")), 1e-9);
        assertEquals(2.0 / 3, s.score(report("A", 10, "", ""), survivor("B", 11, "", "")), 1e-9);
        assertEquals(0.0, s.score(report("A", 10, "", ""), survivor("B", 20, "", "")), 1e-9);
        assertEquals(0.5, s.score(report("A", -1, "", ""), survivor("B", 20, "", "")), 1e-9);
    }

    @Test
    void locationStrategyRecognisesSameNeighbourhood() {
        MatchingStrategyAPI s = new LocationStrategy();
        assertEquals(1.0, s.score(report("A", 1, "Lakeview", ""), survivor("B", 1, "lakeview", "")));
        assertEquals(0.7, s.score(report("A", 1, "Riverside District", ""), survivor("B", 1, "Riverside Bridge", "")), 1e-9);
        assertEquals(0.0, s.score(report("A", 1, "Old Town", ""), survivor("B", 1, "Hilltop", "")));
    }

    @Test
    void descriptionStrategyCountsReportedKeywords() {
        MatchingStrategyAPI s = new DescriptionKeywordStrategy();
        assertEquals(1.0, s.score(report("A", 1, "", "red jacket, scar on left hand"),
                survivor("B", 1, "", "red jacket, blue shirt, small scar on left hand")), 1e-9);
        assertEquals(0.5, s.score(report("A", 1, "", "yellow raincoat"),
                survivor("B", 1, "", "yellow boots")), 1e-9);
    }

    @Test
    void compositeIsAWeightedAverageOfItsChildren() {
        MatchingStrategyAPI always1 = new MatchingStrategyAPI() {
            public double score(MissingPersonReport r, SurvivorRecord s) { return 1.0; }
            public String getName() { return "One"; }
        };
        MatchingStrategyAPI always0 = new MatchingStrategyAPI() {
            public double score(MissingPersonReport r, SurvivorRecord s) { return 0.0; }
            public String getName() { return "Zero"; }
        };
        WeightedCompositeStrategy c = new WeightedCompositeStrategy().add(always1, 3).add(always0, 1);
        MissingPersonReport r = report("A", 1, "", "");
        SurvivorRecord s = survivor("B", 1, "", "");
        assertEquals(0.75, c.score(r, s), 1e-9);
        Map<String, Double> b = c.getBreakdown(r, s);
        assertEquals(1.0, b.get("One"), 1e-9);
        assertEquals(0.0, b.get("Zero"), 1e-9);
    }

    @Test
    void incidentTagBoostsButNeverExcludes() {
        MatchingStrategyAPI s = new IncidentStrategy();
        MissingPersonReport flood = report(person("A", -1, Gender.UNKNOWN, "", ""), null, "FLOOD");
        SurvivorRecord sameTag  = survivor("S", person("B", -1, Gender.UNKNOWN, "", ""), "F1", "FLOOD");
        SurvivorRecord otherTag = survivor("S", person("B", -1, Gender.UNKNOWN, "", ""), "F1", "BLAST");
        SurvivorRecord noTag    = survivor("S", person("B", -1, Gender.UNKNOWN, "", ""), "F1", null);
        assertEquals(1.0, s.score(flood, sameTag), 1e-9);
        assertEquals(0.6, s.score(flood, noTag), 1e-9);
        assertTrue(s.score(flood, otherTag) > 0);        // a wrong tag lowers the score but never removes the candidate
    }

    @Test
    void compositesCanBeNested() {
        WeightedCompositeStrategy inner = new WeightedCompositeStrategy().add(new PhoneticNameStrategy(), 1);
        WeightedCompositeStrategy outer = new WeightedCompositeStrategy().add(inner, 1);
        assertEquals(0.95, outer.score(report("Mohammad Rahman", 1, "", ""), survivor("Muhammed Rahman", 1, "", "")), 1e-9);
    }
}
