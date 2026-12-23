package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** POST /api/cases/{caseId}/siblings: a new case whose report is cloned from an existing one. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class SiblingReportTest {
    private static final String MOHAMMAD = """
            {"fullName": "Mohammad Rahman", "age": 10, "gender": "M",
             "lastKnownLocation": "Harrisburg, Houston", "description": "red jacket",
             "lastSeenRegionId": "TX-GULF", "incidentId": "HCP-EXPL",
             "reporterName": "Aisha Rahman", "reporterPhone": "+1 713 555 0142",
             "reporterEmail": "aisha@example.org", "relationship": "Parent"}""";
    private static final String AMIRA = """
            {"fullName": "Amira Rahman", "age": 7, "gender": "F", "description": "pink scarf"}""";

    private final MockMvc mvc;
    private final EntityManager em;

    @Autowired
    SiblingReportTest(MockMvc mvc, EntityManager em) {
        this.mvc = mvc;
        this.em = em;
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json).with(as(Role.VOLUNTEER)));
    }

    private ResultActions getCase(String caseId) throws Exception {
        return mvc.perform(get("/api/cases/" + caseId).with(as(Role.VOLUNTEER)));
    }

    private static String caseId(ResultActions created) throws Exception {
        return JsonPath.read(created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.caseId");
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    void theSiblingCaseIsSavedWithTheOriginalsReporterAndPlace() throws Exception {
        String original = caseId(postJson("/api/reports", MOHAMMAD));
        flushAndClear();
        String sibling = caseId(postJson("/api/cases/" + original + "/siblings", AMIRA)
                .andExpect(header().string("Location", startsWith("/api/cases/CASE-"))));
        flushAndClear();

        getCase(sibling)
                .andExpect(jsonPath("$.caseId").value(not(original)))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.report.siblingOfCaseId").value(original))
                .andExpect(jsonPath("$.report.fullName").value("Amira Rahman"))
                .andExpect(jsonPath("$.report.age").value(7))
                .andExpect(jsonPath("$.report.gender").value("FEMALE"))
                .andExpect(jsonPath("$.report.description").value("pink scarf"))
                .andExpect(jsonPath("$.report.reporterName").value("Aisha Rahman"))
                .andExpect(jsonPath("$.report.reporterPhone").value("+1 713 555 0142"))
                .andExpect(jsonPath("$.report.reporterEmail").value("aisha@example.org"))
                .andExpect(jsonPath("$.report.relationship").value("Parent"))
                .andExpect(jsonPath("$.report.lastKnownLocation").value("Harrisburg, Houston"))
                .andExpect(jsonPath("$.report.lastSeenRegionId").value("TX-GULF"))
                .andExpect(jsonPath("$.report.incidentId").value("HCP-EXPL"))
                .andExpect(jsonPath("$.history[*].text", hasItem(
                        "Sibling of " + original + " (Mohammad Rahman): report copied from it")));
        getCase(original)
                .andExpect(jsonPath("$.report.fullName").value("Mohammad Rahman"))
                .andExpect(jsonPath("$.report.siblingOfCaseId").value(nullValue()))
                .andExpect(jsonPath("$.history[*].text", hasItem("Sibling report filed: " + sibling + " (Amira Rahman)")));
    }

    @Test
    void anUnknownOriginalIsNotFound() throws Exception {
        postJson("/api/cases/CASE-999999/siblings", AMIRA).andExpect(status().isNotFound());
    }

    @Test
    void theSiblingNeedsAName() throws Exception {
        String original = caseId(postJson("/api/reports", MOHAMMAD));
        postJson("/api/cases/" + original + "/siblings", "{\"fullName\": \" \", \"age\": 7}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void signingInIsRequired() throws Exception {
        mvc.perform(post("/api/cases/CASE-1/siblings").contentType(MediaType.APPLICATION_JSON).content(AMIRA))
                .andExpect(status().isUnauthorized());
    }
}
