package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.importer.ImportService;
import com.reunitenet.security.Role;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Reports, search and the case lifecycle over HTTP, on the full sample dataset.
 * flushAndClear() pushes changes to Postgres and empties Hibernate's cache, so every later read
 * really comes back from the database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@WithMockUser(authorities = "IMPORT_DATA")        // for importing the sample data in @BeforeEach
class CaseFlowTest {
    private static final String MOHAMMAD = """
            {"fullName": "Mohammad Rahman", "age": 10, "gender": "M",
             "lastKnownLocation": "Harrisburg, Houston", "description": "red jacket, scar on left hand",
             "lastSeenRegionId": "TX-GULF", "incidentId": "HCP-EXPL",
             "reporterName": "Aisha Rahman", "reporterPhone": "+1 713 555 0142",
             "reporterEmail": "aisha@example.org", "relationship": "Parent"}""";

    private final MockMvc mvc;
    private final ImportService imports;
    private final EntityManager em;

    @Autowired
    CaseFlowTest(MockMvc mvc, ImportService imports, EntityManager em) {
        this.mvc = mvc;
        this.imports = imports;
        this.em = em;
    }

    @BeforeEach
    void importSampleData() {
        for (String f : TestData.SAMPLE_FILES) imports.importFile(f, TestData.sampleFile(f), null);
    }

    // ---------------------------------------------------------------- helpers

    /** Requests are sent as the coordinator unless a test says otherwise. */
    private ResultActions postJson(String url, String json) throws Exception {
        return postJson(url, json, Role.COORDINATOR);
    }

    private ResultActions postJson(String url, String json, Role role) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json).with(as(role)));
    }

    private ResultActions getAs(String url) throws Exception {
        return mvc.perform(get(url).with(as(Role.COORDINATOR)));
    }

    private String fileMohammad() throws Exception {
        String body = postJson("/api/reports", MOHAMMAD).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.caseId");
    }

    private ResultActions searchFor(String caseId) throws Exception {
        return postJson("/api/matches/search", "{\"caseId\": \"" + caseId + "\"}");
    }

    private ResultActions action(String caseId, String what, String recordId) throws Exception {
        return postJson("/api/cases/" + caseId + "/" + what, recordId == null ? "" : "{\"recordId\": \"" + recordId + "\"}");
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    // ---------------------------------------------------------------- reports

    @Test
    void filingAReportOpensAPriorityCase() throws Exception {
        postJson("/api/reports", MOHAMMAD)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/cases/CASE-")))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value(true))                  // a child
                .andExpect(jsonPath("$.report.reportId").value(startsWith("RPT-")))
                .andExpect(jsonPath("$.history", hasSize(1)));
    }

    @Test
    void invalidReportsAreBadRequests() throws Exception {
        postJson("/api/reports", "{\"reporterName\": \"Aisha\", \"reporterEmail\": \"not-an-email\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        postJson("/api/reports", "{\"fullName\": \"Leo\", \"reporterName\": \"Hector\", \"lastSeenRegionId\": \"MARS\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown region: MARS"));
    }

    // ---------------------------------------------------------------- search

    @Test
    void searchWidensAndTheCandidatesAreSavedOnTheCase() throws Exception {
        String caseId = fileMohammad();
        searchFor(caseId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("CHILD_PRIORITY"))          // default for a child
                .andExpect(jsonPath("$.widened").value(true))
                .andExpect(jsonPath("$.steps", hasSize(2)))
                .andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"))
                .andExpect(jsonPath("$.candidates[0].recordId").value("RC-0042"))
                .andExpect(jsonPath("$.candidates[0].facilityName").value("Red Cross Relief Camp - Baton Rouge"))
                .andExpect(jsonPath("$.candidates[0].breakdown['Phonetic Name']").value(0.95));
        flushAndClear();

        getAs("/api/cases/" + caseId)
                .andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"))
                .andExpect(jsonPath("$.candidates[0].recordId").value("RC-0042"))
                .andExpect(jsonPath("$.candidates[0].lastKnownLocation").value("Evacuated from Harrisburg, Houston"))
                .andExpect(jsonPath("$.candidates[0].description").value(containsString("small scar on left hand")))
                .andExpect(jsonPath("$.candidates[0].breakdown['Description']").value(1.0))
                .andExpect(content().string(containsString(                     // strategy order survives JSONB
                        "\"breakdown\":{\"Phonetic Name\":0.95,\"Age Range (±3)\":1.0,\"Location\":0.7")))
                .andExpect(jsonPath("$.history[*].text", hasItem("Open -> Possible Match")));
    }

    @Test
    void theSearchModeCanBeChosen() throws Exception {
        String caseId = fileMohammad();
        postJson("/api/matches/search", "{\"caseId\": \"" + caseId + "\", \"mode\": \"STANDARD\"}")
                .andExpect(jsonPath("$.mode").value("STANDARD"))
                .andExpect(jsonPath("$.modeLabel").value("Standard search"));
    }

    // ---------------------------------------------------------------- lifecycle

    @Test
    void fullLifecycleFromReviewRequestToReunion() throws Exception {
        String caseId = fileMohammad();
        searchFor(caseId);
        flushAndClear();

        postJson("/api/cases/" + caseId + "/review-request", "{\"recordId\": \"RC-0042\"}", Role.VOLUNTEER)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"))
                .andExpect(jsonPath("$.reviewRequest.recordId").value("RC-0042"))
                .andExpect(jsonPath("$.reviewRequest.requestedBy").value("volunteer"));        // from the token
        flushAndClear();

        action(caseId, "confirm", "RC-0042")
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.confirmedRecordId").value("RC-0042"))
                .andExpect(jsonPath("$.reviewRequest").value(nullValue()));
        flushAndClear();

        action(caseId, "reunite", null)
                .andExpect(jsonPath("$.status").value("REUNITED"))
                .andExpect(jsonPath("$.active").value(false));
        flushAndClear();

        getAs("/api/cases/" + caseId)
                .andExpect(jsonPath("$.status").value("REUNITED"))
                .andExpect(jsonPath("$.confirmedRecordId").value("RC-0042"))
                .andExpect(jsonPath("$.history[*].text", hasItem("Confirmed -> Reunited")));
    }

    @Test
    void rejectingReturnsTheCaseToOpenWithoutCandidates() throws Exception {
        String caseId = fileMohammad();
        searchFor(caseId);
        // End of the search request. Without this, the candidates are added and removed inside one unflushed
        // transaction, and Hibernate still inserted them at the final flush. No single API request does that.
        flushAndClear();
        action(caseId, "reject", null).andExpect(jsonPath("$.status").value("OPEN"));
        flushAndClear();
        getAs("/api/cases/" + caseId)
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.candidates", hasSize(0)));
    }

    @Test
    void illegalTransitionsAreConflicts() throws Exception {
        String caseId = fileMohammad();
        action(caseId, "reunite", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A match must be confirmed first."));
        searchFor(caseId);
        action(caseId, "confirm", "SMH-2201")                              // not one of the candidates
                .andExpect(status().isConflict());
        action(caseId, "confirm", "RC-0042").andExpect(status().isOk());
        searchFor(caseId).andExpect(status().isConflict());                // confirmed cases need no search
    }

    @Test
    void unknownCasesAreNotFound() throws Exception {
        getAs("/api/cases/CASE-999999").andExpect(status().isNotFound());
        searchFor("CASE-999999").andExpect(status().isNotFound());
    }

    @Test
    void theCaseListSummarisesEveryCase() throws Exception {
        String first = fileMohammad();
        String second = fileMohammad();
        searchFor(second);
        flushAndClear();
        String newest = JsonPath.read(getAs("/api/cases/" + second).andReturn().getResponse().getContentAsString(), "$.history[-1].at");
        getAs("/api/cases")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.caseId == '" + first + "')].candidates").value(contains(0)))
                .andExpect(jsonPath("$[?(@.caseId == '" + second + "')].bestScorePercent").value(contains(94)))
                .andExpect(jsonPath("$[?(@.caseId == '" + second + "')].updatedAt").value(contains(newest)));
    }
}
