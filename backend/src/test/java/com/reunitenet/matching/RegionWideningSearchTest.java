package com.reunitenet.matching;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.reunitenet.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Place-based search scenarios, ported from legacy ReunificationFacadeTest.
 * Records and coordinates come from legacy sample-data (region centre = average of its facilities).
 */
class RegionWideningSearchTest {
    private final RegionWideningSearch search = new RegionWideningSearch(
            List.of(new StandardSearchPipeline(), new ChildPrioritySearchPipeline()));

    private static final List<Region> REGIONS = List.of(
            new Region("TX-GULF", "Texas Gulf Coast", 29.587, -95.186, Set.of("HOU-BCC", "HOU-SMH", "GLV-ICS")),
            new Region("LA-SE", "Southeast Louisiana", 30.201, -90.629, Set.of("BTR-RCC", "NOL-CMC")),
            new Region("CA-NORTH", "Northern California", 38.581, -121.494, Set.of("SAC-CFS")),
            new Region("PNW", "Pacific Northwest", 46.561, -122.506, Set.of("SEA-PSR", "PDX-CEC")));

    private static final List<SurvivorRecord> SURVIVORS = List.of(
            survivor("HOU-77", person("Omar Rahman", 9, Gender.MALE, "Third Ward, Houston", "green shirt"), "HOU-BCC", "HCP-EXPL"),
            survivor("RC-0042", person("Muhammed Rahman", 10, Gender.MALE, "Evacuated from Harrisburg, Houston",
                    "red jacket, blue shirt, small scar on left hand, quiet"), "BTR-RCC", "HCP-EXPL"),
            survivor("NOL-15", person("Mohammad Rahman", 41, Gender.MALE, "Mid-City, New Orleans", "grey hoodie"), "NOL-CMC", null),
            survivor("SMH-2201", person("Grace Okafor", 72, Gender.FEMALE, "Kashmere Gardens, Houston",
                    "grey cardigan, walking cane, glasses"), "HOU-SMH", "HURR-DELTA"),
            survivor("CFS-110", person("Grace Okafor", 34, Gender.FEMALE, "Elk Grove", "nurse scrubs, braided hair"), "SAC-CFS", "SAC-FLOOD"),
            survivor("PCE-09", person("Unidentified Boy PCE-09", -1, Gender.MALE, "Seaside OR",
                    "about 3 years old, blue pyjamas, says his name is Leo"), "PDX-CEC", "CASCADIA"));

    @Test
    void searchWidensFromTexasToNearbyLouisiana() {
        MissingPersonReport mohammad = report(person("Mohammad Rahman", 10, Gender.MALE, "Harrisburg, Houston",
                "red jacket, scar on left hand"), "TX-GULF", "HCP-EXPL");
        SearchOutcome o = search.search(mohammad, SearchMode.CHILD_PRIORITY, REGIONS, SURVIVORS);

        assertTrue(o.widened());
        assertEquals(2, o.steps().size());                           // Texas only, then Texas + nearby
        assertEquals("Texas Gulf Coast + 1 nearby region(s)", o.scopeLabel());
        assertEquals("RC-0042", o.results().get(0).recordId());
        assertTrue(o.results().get(0).totalScore() > 0.9);
        for (MatchResult m : o.results()) assertTrue(m.survivor().profile().getApproxAge() < 18);   // adult NOL-15 filtered
    }

    @Test
    void strongMatchInTheSameRegionStopsTheSearch() {
        MissingPersonReport grace = report(person("Grace Okafor", 72, Gender.FEMALE, "Kashmere Gardens, Houston",
                "grey cardigan, walking cane, glasses"), "TX-GULF", "HURR-DELTA");
        SearchOutcome o = search.search(grace, SearchMode.STANDARD, REGIONS, SURVIVORS);

        assertFalse(o.widened());
        assertEquals("Texas Gulf Coast", o.scopeLabel());
        assertEquals("SMH-2201", o.results().get(0).recordId());
        // the 34-year-old Grace Okafor in Sacramento is never reached
        assertTrue(o.results().stream().noneMatch(m -> m.recordId().equals("CFS-110")));
    }

    @Test
    void unknownRegionSearchesEverywhere() {
        MissingPersonReport leo = report(person("Leo", 3, Gender.MALE, "", "blue pyjamas"), null, null);
        SearchOutcome o = search.search(leo, SearchMode.CHILD_PRIORITY, REGIONS, SURVIVORS);

        assertEquals("All regions", o.scopeLabel());
        assertFalse(o.widened());
        assertEquals("PCE-09", o.results().get(0).recordId());
    }

    @Test
    void everyResultCarriesAPerStrategyBreakdown() {
        MissingPersonReport grace = report(person("Grace Okafor", 72, Gender.FEMALE, "", ""), "TX-GULF", null);
        MatchResult best = search.search(grace, SearchMode.STANDARD, REGIONS, SURVIVORS).results().get(0);

        assertEquals(List.of("Phonetic Name", "Age Range (\u00B12)", "Location", "Description", "Incident tag"),
                List.copyOf(best.breakdown().keySet()));
    }

    @Test
    void louisianaIsNearbyButCaliforniaIsNot() {
        assertTrue(REGIONS.get(0).distanceKmTo(REGIONS.get(1)) < RegionWideningSearch.NEARBY_KM);
        assertTrue(REGIONS.get(0).distanceKmTo(REGIONS.get(2)) > RegionWideningSearch.NEARBY_KM);
    }
}
