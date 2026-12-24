package com.reunitenet.notification;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.importer.ImportService;
import com.reunitenet.model.Gender;
import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationEntity.Status;
import com.reunitenet.security.Role;
import com.reunitenet.service.CaseService;
import com.reunitenet.service.FamilyEmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.reunitenet.TestData.as;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * E-mails to families: saved with the case change, sent in the background after it commits.
 * Not @Transactional, because nothing is sent before a real commit. Each test cleans up after itself.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = {"IMPORT_DATA", "FILE_REPORT", "SEARCH_MATCHES", "CONFIRM_MATCH", "REJECT_MATCH", "MARK_REUNITED", "VIEW_DATA"})
class FamilyEmailTest {
    private static final String AISHA = "aisha@example.org";

    /** The real gateway, wrapped so a test can watch it or make it fail. */
    @MockitoSpyBean
    private EmailGatewayAPI gateway;

    private final ImportService imports;
    private final CaseService cases;
    private final FamilyEmailService emails;
    private final TransactionTemplate tx;
    private final MockMvc mvc;
    private final JdbcTemplate jdbc;

    @Autowired
    FamilyEmailTest(ImportService imports, CaseService cases, FamilyEmailService emails, TransactionTemplate tx,
                    MockMvc mvc, JdbcTemplate jdbc) {
        this.imports = imports;
        this.cases = cases;
        this.emails = emails;
        this.tx = tx;
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    @BeforeEach
    void importOneFile() {
        TestData.deleteCasesAndSurvivors(jdbc);
        imports.importFile("btr_redcross_camp.txt", TestData.sampleFile("btr_redcross_camp.txt"), null);
    }

    @AfterEach
    void cleanUp() {
        await().until(() -> count("status = 'PENDING'") == 0);             // let the background thread finish first
        TestData.deleteCasesAndSurvivors(jdbc);
    }

    private int count(String where) {
        return jdbc.queryForObject("SELECT count(*) FROM notification WHERE channel = 'EMAIL' AND " + where, Integer.class);
    }

    /** Files a report and searches, so the case has candidates. */
    private String caseWithCandidates(String reporterEmail) {
        String id = cases.fileReport(TestData.person("Mohammad Rahman", 10, Gender.MALE, "Harrisburg, Houston",
                "red jacket, scar on left hand"), "Aisha Rahman", null, reporterEmail, "Parent", "TX-GULF", "HCP-EXPL").getCaseId();
        cases.search(id, null);
        return id;
    }

    private void confirmBest(String caseId) {
        cases.confirm(caseId, cases.get(caseId).getCandidates().get(0).recordId());
    }

    private void awaitCount(int n, Status status) {
        await().atMost(Duration.ofSeconds(10)).until(() -> count("status = '" + status + "'") == n);
    }

    @Test
    void confirmingAndReunitingEachEmailTheFamily() {
        String id = caseWithCandidates(AISHA);
        confirmBest(id);
        awaitCount(1, Status.SENT);
        cases.markReunited(id);
        awaitCount(2, Status.SENT);

        List<NotificationEntity> sent = emails.forCase(id);                 // newest first
        assertTrue(sent.get(0).getMessage().contains("Mohammad Rahman has been reunited"));
        assertTrue(sent.get(1).getMessage().contains("A match for Mohammad Rahman has been confirmed"));
        assertEquals(AISHA, sent.get(1).getRecipient());
        assertEquals("simulated", sent.get(1).getDeliveredVia());
        assertNotNull(sent.get(1).getSentAt());
        verify(gateway, times(2)).send(eq(AISHA), eq("ReuniteNet update on " + id), any());
    }

    @Test
    void theEmailNeverSaysWhereThePersonIs() {
        String id = caseWithCandidates(AISHA);
        String facility = cases.get(id).getCandidates().get(0).survivor().facilityName();
        confirmBest(id);
        String body = emails.forCase(id).get(0).getMessage();
        assertFalse(body.contains(facility), body);
        assertFalse(body.contains("Baton Rouge"), body);
    }

    @Test
    void nothingIsWrittenWithoutAnAddressOrWithoutNews() {
        confirmBest(caseWithCandidates(null));
        cases.reject(caseWithCandidates(AISHA));
        assertEquals(0, count("true"));
    }

    @Test
    void aFailedEmailIsRecordedAndTheCaseStaysConfirmed() {
        doThrow(new IllegalStateException("mail server is down")).when(gateway).send(any(), any(), any());
        String id = caseWithCandidates(AISHA);
        confirmBest(id);
        awaitCount(1, Status.FAILED);
        assertEquals("mail server is down", emails.forCase(id).get(0).getError());
        assertEquals(CaseStatus.CONFIRMED, cases.get(id).getStatus());
    }

    @Test
    void aSlowMailServerDoesNotHoldUpTheCoordinator() {
        CountDownLatch serverAnswers = new CountDownLatch(1);
        doAnswer(call -> serverAnswers.await(10, TimeUnit.SECONDS)).when(gateway).send(any(), any(), any());
        try {
            String id = caseWithCandidates(AISHA);
            confirmBest(id);                                                // returns although the server is still silent
            assertEquals(CaseStatus.CONFIRMED, cases.get(id).getStatus());
            assertEquals(Status.PENDING, emails.forCase(id).get(0).getStatus());
        } finally {
            serverAnswers.countDown();
        }
        awaitCount(1, Status.SENT);
    }

    @Test
    void aRolledBackConfirmationSendsNothing() {
        String id = caseWithCandidates(AISHA);
        tx.executeWithoutResult(t -> {
            confirmBest(id);
            assertEquals(1, count("status = 'PENDING'"));                   // saved with the change...
            t.setRollbackOnly();
        });
        assertEquals(0, count("true"));                                     // ...and undone with it
        assertEquals(CaseStatus.POSSIBLE_MATCH, cases.get(id).getStatus());
        verify(gateway, after(300).never()).send(any(), any(), any());
    }

    @Test
    void theEndpointListsTheCasesEmails() throws Exception {
        String id = caseWithCandidates(AISHA);
        confirmBest(id);
        awaitCount(1, Status.SENT);
        mvc.perform(get("/api/cases/" + id + "/emails").with(as(Role.VOLUNTEER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("SENT"))
                .andExpect(jsonPath("$[0].deliveredVia").value("simulated"))
                .andExpect(jsonPath("$[0].recipient").value(AISHA))
                .andExpect(jsonPath("$[0].subject").value("ReuniteNet update on " + id));
        mvc.perform(get("/api/cases/CASE-999999/emails").with(as(Role.VOLUNTEER))).andExpect(status().isNotFound());
        mvc.perform(get("/api/cases/" + id + "/emails").with(anonymous())).andExpect(status().isUnauthorized());
    }
}
