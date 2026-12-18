package com.reunitenet.matching;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static com.reunitenet.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

/** Template Method: the fixed skeleton and each pipeline's custom steps. */
class MatchingPipelineTest {
    private final MissingPersonReport boy = report(person("Leo Diaz", 5, Gender.MALE, "", "blue pyjamas"), null, null);

    @Test
    void eachPipelineServesOneMode() {
        assertEquals(SearchMode.STANDARD, new StandardSearchPipeline().getMode());
        assertEquals(SearchMode.CHILD_PRIORITY, new ChildPrioritySearchPipeline().getMode());
        assertEquals("Child-priority search", SearchMode.CHILD_PRIORITY.getLabel());
    }

    @Test
    void standardSearchExcludesADifferentRecordedGender() {
        SurvivorRecord girl = survivor("S1", person("Leo Diaz", 5, Gender.FEMALE, "", "blue pyjamas"), "F1", null);
        SurvivorRecord unknown = survivor("S2", person("Leo Diaz", 5, Gender.UNKNOWN, "", "blue pyjamas"), "F1", null);
        List<MatchResult> r = new StandardSearchPipeline().run(boy, List.of(girl, unknown));
        assertEquals(List.of("S2"), r.stream().map(MatchResult::recordId).toList());
    }

    @Test
    void childSearchOnlyConsidersMinorsAndUnknownAges() {
        SurvivorRecord adult = survivor("S1", person("Leo Diaz", 30, Gender.MALE, "", "blue pyjamas"), "F1", null);
        SurvivorRecord unknownAge = survivor("S2", person("Leo Diaz", -1, Gender.MALE, "", "blue pyjamas"), "F1", null);
        List<MatchResult> r = new ChildPrioritySearchPipeline().run(boy, List.of(adult, unknownAge));
        assertEquals(List.of("S2"), r.stream().map(MatchResult::recordId).toList());
    }

    @Test
    void resultsAreRankedBestFirstAndTrimmedToEight() {
        List<SurvivorRecord> twelve = IntStream.range(0, 12)
                .mapToObj(i -> survivor("S" + i, person("Leo Diaz", 5 + i % 3, Gender.MALE, "", "blue pyjamas"), "F1", null))
                .toList();
        List<MatchResult> r = new StandardSearchPipeline().run(boy, twelve);
        assertEquals(AbstractMatchingPipeline.MAX_RESULTS, r.size());
        for (int i = 1; i < r.size(); i++) assertTrue(r.get(i - 1).totalScore() >= r.get(i).totalScore());
    }

    @Test
    void childSearchUsesALowerThreshold() {
        // A weak candidate that only the child pipeline keeps (its minimum score is 0.35 instead of 0.45)
        SurvivorRecord weak = survivor("S1", person("Unknown Child", -1, Gender.UNKNOWN, "", "blue pyjamas"), "F1", null);
        assertTrue(new StandardSearchPipeline().run(boy, List.of(weak)).isEmpty());
        assertEquals(1, new ChildPrioritySearchPipeline().run(boy, List.of(weak)).size());
    }
}
