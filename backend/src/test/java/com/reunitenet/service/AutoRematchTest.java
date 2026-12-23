package com.reunitenet.service;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.importer.ImportService;
import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import com.reunitenet.security.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Observer: importing new data re-matches active cases. Ported from legacy Milestone2Test.
 * Not @Transactional like the other tests: the listener only runs after a real commit, so each test
 * commits and cleans up after itself.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = {"IMPORT_DATA", "FILE_REPORT", "SEARCH_MATCHES", "REQUEST_REVIEW", "CONFIRM_MATCH", "VIEW_DATA"})
class AutoRematchTest {
    private static final String NEW_FILE = "btr_redcross_camp.txt";          // holds RC-0042, the boy Mohammad's family wants

    private final ImportService imports;
    private final CaseService cases;
    private final MockMvc mvc;
    private final JdbcTemplate jdbc;

    @Autowired
    AutoRematchTest(ImportService imports, CaseService cases, MockMvc mvc, JdbcTemplate jdbc) {
        this.imports = imports;
        this.cases = cases;
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    @BeforeEach
    void importEveryOtherFile() {
        TestData.deleteCasesAndSurvivors(jdbc);
        TestData.SAMPLE_FILES.stream().filter(f -> !f.equals(NEW_FILE)).forEach(this::importFile);
    }

    @AfterEach
    void cleanUp() { TestData.deleteCasesAndSurvivors(jdbc); }

    private void importFile(String name) { imports.importFile(name, TestData.sampleFile(name), null); }

    private String fileMohammad() {
        return cases.fileReport(TestData.person("Mohammad Rahman", 10, Gender.MALE, "Harrisburg, Houston",
                        "red jacket, scar on left hand"), "Aisha Rahman", "+1 713 555 0142", "aisha@example.org", "Parent",
                "TX-GULF", "HCP-EXPL").getCaseId();
    }

    private static List<String> candidateIds(ReunificationCase c) {
        return c.getCandidates().stream().map(MatchResult::recordId).toList();
    }

    @Test
    void importingNewDataReMatchesOpenCasesAndRaisesAnAlert() throws Exception {
        String caseId = fileMohammad();
        assertEquals(CaseStatus.OPEN, cases.get(caseId).getStatus());

        importFile(NEW_FILE);

        ReunificationCase c = cases.get(caseId);
        assertEquals(CaseStatus.POSSIBLE_MATCH, c.getStatus());
        assertEquals("RC-0042", c.getCandidates().get(0).recordId());
        assertTrue(c.getHistory().stream().anyMatch(h -> h.text().startsWith("Auto re-match after importing " + NEW_FILE)));
        mvc.perform(get("/api/alerts").with(as(Role.VOLUNTEER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].caseId").value(caseId))
                .andExpect(jsonPath("$[0].at").isNotEmpty())
                .andExpect(jsonPath("$[0].message", allOf(startsWith("Mohammad Rahman: "),
                        containsString("Red Cross Relief Camp - Baton Rouge (94%)"))));
    }

    @Test
    void currentCandidatesAndTheReviewRequestAreKept() {
        String caseId = fileMohammad();
        cases.search(caseId, null);
        List<String> before = candidateIds(cases.get(caseId));
        assertFalse(before.isEmpty());
        assertFalse(before.contains("RC-0042"));
        cases.requestReview(caseId, before.get(0), null);

        importFile(NEW_FILE);

        ReunificationCase c = cases.get(caseId);
        assertEquals("RC-0042", c.getCandidates().get(0).recordId());
        assertTrue(candidateIds(c).containsAll(before));
        assertEquals(before.get(0), c.getReviewRequest().recordId());
    }

    @Test
    void confirmedCasesAreLeftAlone() throws Exception {
        String caseId = fileMohammad();
        cases.search(caseId, null);
        cases.confirm(caseId, cases.get(caseId).getCandidates().get(0).recordId());
        List<String> before = candidateIds(cases.get(caseId));

        importFile(NEW_FILE);

        assertEquals(CaseStatus.CONFIRMED, cases.get(caseId).getStatus());
        assertEquals(before, candidateIds(cases.get(caseId)));
        mvc.perform(get("/api/alerts").with(as(Role.COORDINATOR))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void importingTheSameFileAgainRaisesNoSecondAlert() throws Exception {
        fileMohammad();
        importFile(NEW_FILE);
        importFile(NEW_FILE);
        mvc.perform(get("/api/alerts").with(as(Role.COORDINATOR))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void readingAlertsRequiresSigningIn() throws Exception {
        mvc.perform(get("/api/alerts").with(anonymous())).andExpect(status().isUnauthorized());
    }
}
