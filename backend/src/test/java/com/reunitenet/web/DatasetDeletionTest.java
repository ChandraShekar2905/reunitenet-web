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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static com.reunitenet.TestData.as;
import static com.reunitenet.TestData.sampleFile;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** A coordinator asks for an import to be deleted; an administrator deletes or keeps it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class DatasetDeletionTest {
    private static final String CAMP = "btr_redcross_camp.txt";                 // has Muhammed Rahman, RC-0042
    private static final String SHELTER = "hou_bayou_city_shelter.csv";         // has Ahmed Rahman, a weaker match

    private final MockMvc mvc;
    private final EntityManager em;

    @Autowired
    DatasetDeletionTest(MockMvc mvc, EntityManager em) {
        this.mvc = mvc;
        this.em = em;
    }

    /** Flushes and clears after each request, as if it had its own persistence context like in the real app. */
    private ResultActions send(Role role, AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        ResultActions result = mvc.perform(request.with(as(role)));
        em.flush();
        em.clear();
        return result;
    }

    private ResultActions postJson(Role role, String url, String json) throws Exception {
        return send(role, post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String read(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), path).toString();
    }

    private String importFile(String name) throws Exception {
        return read(send(Role.COORDINATOR, multipart("/api/imports").file(new MockMultipartFile("file", name, "text/plain",
                sampleFile(name).getBytes(StandardCharsets.UTF_8)))).andExpect(status().isCreated()), "$.datasetId");
    }

    /** A case for Mohammad, already searched. */
    private String searchedCase() throws Exception {
        String id = read(postJson(Role.VOLUNTEER, "/api/reports", """
                {"fullName": "Mohammad Rahman", "age": 10, "gender": "M", "description": "red jacket, scar on left hand",
                 "lastKnownLocation": "Harrisburg, Houston", "reporterName": "Aisha Rahman"}""").andExpect(status().isCreated()), "$.caseId");
        search(id);
        return id;
    }

    private void search(String caseId) throws Exception {
        postJson(Role.VOLUNTEER, "/api/matches/search", "{\"caseId\": \"" + caseId + "\"}").andExpect(status().isOk());
    }

    private ResultActions theCase(String id) throws Exception { return send(Role.VOLUNTEER, get("/api/cases/" + id)); }

    private ResultActions request(Role role, String dataset, String json) throws Exception {
        return postJson(role, "/api/imports/" + dataset + "/deletion-request", json);
    }

    private ResultActions remove(String dataset) throws Exception { return send(Role.ADMIN, delete("/api/imports/" + dataset)); }

    private ResultActions impact(String dataset) throws Exception {
        return send(Role.ADMIN, get("/api/imports/" + dataset + "/deletion-impact"));
    }

    // ---------------------------------------------------------------- asking and keeping

    @Test
    void aRequestShowsInTheListUntilItIsDeclined() throws Exception {
        String id = importFile(CAMP);
        request(Role.COORDINATOR, id, "{\"reason\": \" Wrong file \"}").andExpect(status().isNoContent());
        send(Role.ADMIN, get("/api/imports"))
                .andExpect(jsonPath("$[0].deletionRequestedBy").value("coordinator"))
                .andExpect(jsonPath("$[0].deletionRequesterRole").value("COORDINATOR"))
                .andExpect(jsonPath("$[0].deletionReason").value("Wrong file"))
                .andExpect(jsonPath("$[0].deletionRequestedAt").isNotEmpty());
        request(Role.COORDINATOR, id, "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The deletion of " + CAMP + " has already been requested."));

        send(Role.ADMIN, delete("/api/imports/" + id + "/deletion-request")).andExpect(status().isNoContent());
        send(Role.ADMIN, get("/api/imports")).andExpect(jsonPath("$[0].datasetId").value(id))
                .andExpect(jsonPath("$[0].deletionRequestedBy").value(nullValue()));
        send(Role.ADMIN, delete("/api/imports/" + id + "/deletion-request")).andExpect(status().isConflict());
        request(Role.COORDINATOR, id, "{\"reason\": \"  \"}").andExpect(status().isNoContent());         // may ask again
        send(Role.ADMIN, get("/api/imports")).andExpect(jsonPath("$[0].deletionReason").value(nullValue()));
    }

    @Test
    void theListIsTheLatestTenUnlessAllAreAskedFor() throws Exception {
        for (int i = 1; i <= 11; i++) {
            String csv = "# facility-id: HOU-BCC\nshelter_id,full_name,age,sex,found_at,description,photo,registered\n"
                    + "X-" + i + ",Ana Diaz,8,F,Here,notes,,2026-11-13\n";
            send(Role.COORDINATOR, multipart("/api/imports").file(new MockMultipartFile("file", i + ".csv", "text/plain", csv.getBytes())));
        }
        send(Role.COORDINATOR, get("/api/imports")).andExpect(jsonPath("$", hasSize(10))).andExpect(jsonPath("$[0].fileName").value("11.csv"));
        send(Role.COORDINATOR, get("/api/imports?all=true")).andExpect(jsonPath("$", hasSize(11))).andExpect(jsonPath("$[10].fileName").value("1.csv"));
    }

    // ---------------------------------------------------------------- deleting

    @Test
    void deletingRemovesThePeopleAndTheFileCanBeImportedAgain() throws Exception {
        String id = importFile(CAMP);
        importFile(SHELTER);
        request(Role.COORDINATOR, id, "{}");
        remove(id).andExpect(status().isOk()).andExpect(jsonPath("$.people").value(12))
                .andExpect(jsonPath("$.changedCases", empty()));

        send(Role.ADMIN, get("/api/imports")).andExpect(jsonPath("$[*].fileName", contains(SHELTER)));
        send(Role.ADMIN, get("/api/facilities"))
                .andExpect(jsonPath("$[?(@.facilityId == 'BTR-RCC')].survivors", contains(0)));
        remove(id).andExpect(status().isNotFound());
        importFile(CAMP);
    }

    @Test
    void aCaseWithOtherCandidatesKeepsThem() throws Exception {
        String camp = importFile(CAMP);
        importFile(SHELTER);
        String c = searchedCase();
        theCase(c).andExpect(jsonPath("$.candidates[*].recordId", hasItem("RC-0042")))
                .andExpect(jsonPath("$.candidates.length()", greaterThan(1)));

        impact(camp).andExpect(jsonPath("$.changedCases", contains(c))).andExpect(jsonPath("$.reopenedCases", empty()));
        remove(camp).andExpect(status().isOk());
        theCase(c).andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"))
                .andExpect(jsonPath("$.candidates[*].recordId", not(hasItem("RC-0042"))))
                .andExpect(jsonPath("$.candidates", not(empty())))
                .andExpect(jsonPath("$.history[-1].text", startsWith(CAMP + " was deleted: ")));
    }

    @Test
    void aCaseLeftWithNobodyIsOpenAgainAndItsReviewIsGone() throws Exception {
        String camp = importFile(CAMP);
        String c = searchedCase();
        postJson(Role.VOLUNTEER, "/api/cases/" + c + "/review-request", "{\"recordId\": \"RC-0042\"}").andExpect(status().isOk());

        impact(camp).andExpect(jsonPath("$.people").value(12)).andExpect(jsonPath("$.reopenedCases", contains(c)))
                .andExpect(jsonPath("$.blockingCases", empty()));
        theCase(c).andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"));                // a preview changes nothing

        remove(camp).andExpect(status().isOk()).andExpect(jsonPath("$.reopenedCases", contains(c)));
        theCase(c).andExpect(jsonPath("$.status").value("OPEN")).andExpect(jsonPath("$.candidates", empty()))
                .andExpect(jsonPath("$.reviewRequest").value(nullValue()));
        importFile(CAMP);
        search(c);
        theCase(c).andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"));
    }

    @Test
    void aConfirmedOrReunitedMatchBlocksTheDeletionAndNothingChanges() throws Exception {
        String camp = importFile(CAMP);
        String confirmed = searchedCase();
        String possible = searchedCase();
        postJson(Role.COORDINATOR, "/api/cases/" + confirmed + "/confirm", "{\"recordId\": \"RC-0042\"}").andExpect(status().isOk());
        for (String status : new String[]{"CONFIRMED", "REUNITED"}) {
            impact(camp).andExpect(jsonPath("$.blockingCases", contains(confirmed)));
            remove(camp).andExpect(status().isConflict()).andExpect(jsonPath("$.detail")
                    .value(CAMP + " cannot be deleted: the confirmed match of " + confirmed + " is in it."));
            theCase(confirmed).andExpect(jsonPath("$.status").value(status));
            theCase(possible).andExpect(jsonPath("$.status").value("POSSIBLE_MATCH"));
            postJson(Role.COORDINATOR, "/api/cases/" + confirmed + "/reunite", "");
        }
        send(Role.ADMIN, get("/api/imports")).andExpect(jsonPath("$", hasSize(1)));
    }

    // ---------------------------------------------------------------- who may, and the audit trail

    @Test
    void onlyAdministratorsDeleteAndVolunteersCannotEvenAsk() throws Exception {
        String id = importFile(CAMP);
        for (Role role : new Role[]{Role.COORDINATOR, Role.VOLUNTEER}) {
            send(role, delete("/api/imports/" + id)).andExpect(status().isForbidden());
            send(role, delete("/api/imports/" + id + "/deletion-request")).andExpect(status().isForbidden());
            send(role, get("/api/imports/" + id + "/deletion-impact")).andExpect(status().isForbidden());
        }
        request(Role.VOLUNTEER, id, "{}").andExpect(status().isForbidden());
        mvc.perform(delete("/api/imports/" + id)).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownImportsAndLongReasonsAreRefused() throws Exception {
        request(Role.COORDINATOR, "DS-0", "{}").andExpect(status().isNotFound());
        remove("DS-0").andExpect(status().isNotFound());
        impact("DS-0").andExpect(status().isNotFound());
        request(Role.COORDINATOR, importFile(CAMP), "{\"reason\": \"" + "x".repeat(301) + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void everyStepIsAudited() throws Exception {
        String id = importFile(CAMP);
        String file = CAMP + " (" + id + ")";
        request(Role.COORDINATOR, id, "{}");
        send(Role.ADMIN, delete("/api/imports/" + id + "/deletion-request"));
        remove(id);
        send(Role.ADMIN, get("/api/audit?type=IMPORT")).andExpect(jsonPath("$.entries[*].description", contains(
                "Delete " + file + ": 12 people, 0 case(s) changed", "Decline deletion of " + file,
                "Request deletion of " + file, "Import " + CAMP + " (12 people)")));
    }
}
