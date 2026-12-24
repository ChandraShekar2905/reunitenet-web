package com.reunitenet.audit;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Every change over HTTP leaves one audit entry with who, in which role, and what. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class AuditTrailTest {
    private static final String FILE = "btr_redcross_camp.txt";
    private static final String MOHAMMAD = """
            {"fullName": "Mohammad Rahman", "age": 10, "gender": "M", "description": "red jacket, scar on left hand",
             "lastKnownLocation": "Harrisburg, Houston", "reporterName": "Aisha Rahman"}""";
    private static final String RC_0042 = "{\"recordId\": \"RC-0042\"}";

    private final MockMvc mvc;
    private final ApplicationEventPublisher events;
    private final EntityManager em;

    @Autowired
    AuditTrailTest(MockMvc mvc, ApplicationEventPublisher events, EntityManager em) {
        this.mvc = mvc;
        this.events = events;
        this.em = em;
    }

    /** Flushes and clears after each request, as if it had its own persistence context like in the real app. */
    private ResultActions send(Role role, String url, String json) throws Exception {
        ResultActions result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json).with(as(role)));
        em.flush();
        em.clear();
        return result;
    }

    private void importFile() throws Exception {
        mvc.perform(multipart("/api/imports").file(new MockMultipartFile("file", FILE, "text/plain",
                TestData.sampleFile(FILE).getBytes(StandardCharsets.UTF_8))).with(as(Role.COORDINATOR)));
    }

    private String file(Role role, String url, String json) throws Exception {
        return JsonPath.read(send(role, url, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.caseId");
    }

    private ResultActions audit(Role role) throws Exception {
        return mvc.perform(get("/api/audit").with(as(role)));
    }

    @Test
    void everyActionIsRecordedNewestFirst() throws Exception {
        importFile();
        String c = file(Role.VOLUNTEER, "/api/reports", MOHAMMAD);
        String s = file(Role.VOLUNTEER, "/api/cases/" + c + "/siblings", "{\"fullName\": \"Amira Rahman\"}");
        String search = "{\"caseId\": \"" + c + "\"}";
        send(Role.VOLUNTEER, "/api/matches/search", search).andExpect(status().isOk());
        send(Role.COORDINATOR, "/api/cases/" + c + "/reject", "").andExpect(status().isOk());
        send(Role.VOLUNTEER, "/api/matches/search", search).andExpect(status().isOk());
        send(Role.VOLUNTEER, "/api/cases/" + c + "/review-request", RC_0042).andExpect(status().isOk());
        send(Role.COORDINATOR, "/api/cases/" + c + "/confirm", RC_0042).andExpect(status().isOk());
        send(Role.COORDINATOR, "/api/cases/" + c + "/reunite", "").andExpect(status().isOk());

        audit(Role.COORDINATOR)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[*].description", contains(
                        "Mark " + c + " reunited",
                        "Confirm match RC-0042 for " + c,
                        "Request review of RC-0042 for " + c,
                        "Child-priority search for " + c,
                        "Reject candidates for " + c,
                        "Child-priority search for " + c,
                        "File sibling report for Amira Rahman (" + s + ", sibling of " + c + ")",
                        "File report for Mohammad Rahman (" + c + ")",
                        "Import " + FILE + " (12 people)")))
                .andExpect(jsonPath("$.entries[1].username").value("coordinator"))
                .andExpect(jsonPath("$.entries[1].role").value("COORDINATOR"))
                .andExpect(jsonPath("$.entries[1].caseId").value(c))
                .andExpect(jsonPath("$.entries[1].at").isNotEmpty())
                .andExpect(jsonPath("$.entries[2].username").value("volunteer"))
                .andExpect(jsonPath("$.entries[8].caseId").value(nullValue()))
                .andExpect(jsonPath("$.total").value(9));
    }

    @Test
    void refusedActionsAreNotRecorded() throws Exception {
        String c = file(Role.VOLUNTEER, "/api/reports", MOHAMMAD);
        send(Role.COORDINATOR, "/api/cases/" + c + "/reunite", "").andExpect(status().isConflict());
        send(Role.VOLUNTEER, "/api/cases/" + c + "/confirm", RC_0042).andExpect(status().isForbidden());
        audit(Role.ADMIN).andExpect(jsonPath("$.total").value(1));             // only the report
    }

    @Test
    @WithMockUser
    void longTrailsComeInPages() throws Exception {
        for (int i = 1; i <= 51; i++) events.publishEvent(new ActionPerformed(ActionType.SEARCH, null, "Action " + i));
        audit(Role.ADMIN)
                .andExpect(jsonPath("$.entries", hasSize(50)))
                .andExpect(jsonPath("$.entries[0].description").value("Action 51"))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/audit?page=1").with(as(Role.ADMIN)))
                .andExpect(jsonPath("$.entries[*].description", contains("Action 1")))
                .andExpect(jsonPath("$.page").value(1));
        mvc.perform(get("/api/audit?page=-1").with(as(Role.ADMIN))).andExpect(status().isBadRequest());
    }

    @Test
    void theTrailCanBeFilteredByPersonAndKindOfAction() throws Exception {
        importFile();
        String c = file(Role.VOLUNTEER, "/api/reports", MOHAMMAD);
        String search = "{\"caseId\": \"" + c + "\"}";
        send(Role.VOLUNTEER, "/api/matches/search", search);
        send(Role.COORDINATOR, "/api/matches/search", search);
        send(Role.VOLUNTEER, "/api/cases/" + c + "/review-request", RC_0042);
        send(Role.COORDINATOR, "/api/cases/" + c + "/confirm", RC_0042);

        filtered("type=DECISION").andExpect(jsonPath("$.entries[*].description", contains("Confirm match RC-0042 for " + c)));
        filtered("type=REVIEW").andExpect(jsonPath("$.total").value(1));
        filtered("type=IMPORT").andExpect(jsonPath("$.total").value(1));
        filtered("type=SEARCH").andExpect(jsonPath("$.total").value(2));
        filtered("username=volunteer").andExpect(jsonPath("$.total").value(3));
        filtered("username=volunteer&type=SEARCH")
                .andExpect(jsonPath("$.entries[*].username", contains("volunteer")))
                .andExpect(jsonPath("$.usernames", contains("coordinator", "volunteer")));      // everyone, not only the match
        filtered("type=EXPORT").andExpect(jsonPath("$.entries", empty()));
        mvc.perform(get("/api/audit?type=NONSENSE").with(as(Role.ADMIN))).andExpect(status().isBadRequest());
    }

    private ResultActions filtered(String query) throws Exception {
        return mvc.perform(get("/api/audit?" + query).with(as(Role.ADMIN))).andExpect(status().isOk());
    }

    @Test
    void volunteersAndStrangersCannotReadIt() throws Exception {
        audit(Role.VOLUNTEER).andExpect(status().isForbidden());
        mvc.perform(get("/api/audit")).andExpect(status().isUnauthorized());
    }
}
