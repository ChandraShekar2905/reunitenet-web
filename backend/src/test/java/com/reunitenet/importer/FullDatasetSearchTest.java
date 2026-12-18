package com.reunitenet.importer;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.matching.Region;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.matching.SearchMode;
import com.reunitenet.matching.SearchOutcome;
import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.persistence.IncidentRepository;
import com.reunitenet.persistence.RegistryReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.reunitenet.TestData.person;
import static com.reunitenet.TestData.report;
import static org.junit.jupiter.api.Assertions.*;

/**
 * All nine legacy sample files imported into Postgres, then searched.
 * Ported from legacy ReunificationFacadeTest, which ran the same scenarios on the same data.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@WithMockUser(authorities = "IMPORT_DATA")        // ImportService is guarded by @PreAuthorize
class FullDatasetSearchTest {
    private final ImportService imports;
    private final RegistryReader registry;
    private final RegionWideningSearch search;
    private final IncidentRepository incidents;
    private List<Region> regions;
    private List<SurvivorRecord> survivors;

    @Autowired
    FullDatasetSearchTest(ImportService imports, RegistryReader registry, RegionWideningSearch search,
                          IncidentRepository incidents) {
        this.imports = imports;
        this.registry = registry;
        this.search = search;
        this.incidents = incidents;
    }

    @BeforeEach
    void importEverything() {
        for (String f : TestData.SAMPLE_FILES) imports.importFile(f, TestData.sampleFile(f), null);
        regions = registry.regions();
        survivors = registry.survivors();
    }

    @Test
    void allFacilitiesAreCombinedAndLinkedToPlaces() {
        assertEquals(90, survivors.size());
        assertEquals(9, survivors.stream().map(SurvivorRecord::facilityId).distinct().count());
        assertEquals(5, survivors.stream().map(SurvivorRecord::incidentId).filter(Objects::nonNull).distinct().count());
        assertEquals(5, incidents.count());                    // no unclassified tags in the sample data
    }

    @Test
    void searchWidensFromTexasToNearbyLouisiana() {
        MissingPersonReport mohammad = report(person("Mohammad Rahman", 10, Gender.MALE, "Harrisburg, Houston",
                "red jacket, scar on left hand"), "TX-GULF", "HCP-EXPL");
        SearchOutcome o = search.search(mohammad, SearchMode.CHILD_PRIORITY, regions, survivors);
        assertTrue(o.widened());
        assertEquals(2, o.steps().size());                     // Texas only, then Texas + nearby
        assertEquals("RC-0042", o.results().get(0).recordId());
        assertTrue(o.results().get(0).totalScore() > 0.9);
        o.results().forEach(m -> assertTrue(m.survivor().profile().getApproxAge() < 18));
    }

    @Test
    void strongMatchInTheSameRegionStopsTheSearch() {
        MissingPersonReport grace = report(person("Grace Okafor", 72, Gender.FEMALE, "Kashmere Gardens, Houston",
                "grey cardigan, walking cane, glasses"), "TX-GULF", "HURR-DELTA");
        SearchOutcome o = search.search(grace, SearchMode.STANDARD, regions, survivors);
        assertFalse(o.widened());
        assertEquals("Texas Gulf Coast", o.scopeLabel());
        assertEquals("SMH-2201", o.results().get(0).recordId());
        assertTrue(o.results().stream().noneMatch(m -> m.recordId().equals("CFS-110")));
    }

    @Test
    void unknownRegionSearchesEverywhere() {
        MissingPersonReport leo = report(person("Leo", 3, Gender.MALE, "", "blue pyjamas"), null, null);
        SearchOutcome o = search.search(leo, SearchMode.CHILD_PRIORITY, regions, survivors);
        assertEquals("All regions", o.scopeLabel());
        assertEquals("PCE-09", o.results().get(0).recordId());
    }
}
