package com.reunitenet.service;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.importer.ImportService;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Two changes to one case at the same moment. Every search runs after its case is loaded and before it is saved,
 * so whileSearching() slips a second, committed change into exactly that gap: the clash happens every time,
 * with no threads or sleeps.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = {"IMPORT_DATA", "FILE_REPORT", "SEARCH_MATCHES", "REQUEST_REVIEW", "CONFIRM_MATCH", "VIEW_DATA", "DELETE_DATASET"})
class ConcurrentCaseChangesTest {
    private static final String NEW_FILE = "btr_redcross_camp.txt";

    @MockitoSpyBean
    private RegionWideningSearch search;                 // the real search, plus a hook

    private final ImportService imports;
    private final CaseService cases;
    private final DatasetDeletionService deletion;
    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate otherTransaction;

    @Autowired
    ConcurrentCaseChangesTest(ImportService imports, CaseService cases, DatasetDeletionService deletion, MockMvc mvc, JdbcTemplate jdbc,
                              PlatformTransactionManager transactions) {
        this.imports = imports;
        this.cases = cases;
        this.deletion = deletion;
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.otherTransaction = new TransactionTemplate(transactions);
        this.otherTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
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
                        "red jacket, scar on left hand"), "Aisha Rahman", null, null, "Parent", "TX-GULF", "HCP-EXPL").getCaseId();
    }

    /** During the next search only, another user's change is made and committed. */
    private void whileSearching(Runnable change) {
        AtomicBoolean done = new AtomicBoolean();
        doAnswer(call -> {
            if (done.compareAndSet(false, true)) otherTransaction.executeWithoutResult(tx -> change.run());
            return call.callRealMethod();
        }).when(search).search(any(), any(), any(), any());
    }

    /** Sent as this class's mock user. Spring Security clears the login after a request, so it is put back. */
    private ResultActions searchOverHttp(String caseId) throws Exception {
        SecurityContext login = SecurityContextHolder.getContext();
        try {
            return mvc.perform(post("/api/matches/search").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caseId\": \"" + caseId + "\"}"));
        } finally {
            SecurityContextHolder.setContext(login);
        }
    }

    private List<String> candidateIds(String caseId) {
        return cases.get(caseId).getCandidates().stream().map(MatchResult::recordId).toList();
    }

    private int alerts() { return jdbc.queryForObject("SELECT count(*) FROM notification", Integer.class); }

    @Test
    void aSearchCannotOverwriteAConfirmation() throws Exception {
        String caseId = fileMohammad();
        cases.search(caseId, null);
        String match = candidateIds(caseId).get(0);
        whileSearching(() -> cases.confirm(caseId, match));

        searchOverHttp(caseId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This case was just changed by someone else. Reload the page and try again."));

        ReunificationCase c = cases.get(caseId);
        assertEquals(CaseStatus.CONFIRMED, c.getStatus());
        assertEquals(match, c.getConfirmedMatch().recordId());
    }

    @Test
    void twoSearchesAtOnceAreAConflictNotAServerError() throws Exception {
        String caseId = fileMohammad();
        whileSearching(() -> cases.search(caseId, null));              // both insert the same candidates
        searchOverHttp(caseId).andExpect(status().isConflict());
        assertFalse(candidateIds(caseId).isEmpty());
    }

    @Test
    void reMatchingTriesAgainAndKeepsBothChanges() {
        String caseId = fileMohammad();
        cases.search(caseId, null);
        String reviewed = candidateIds(caseId).get(0);
        whileSearching(() -> cases.requestReview(caseId, reviewed, null));

        importFile(NEW_FILE);

        assertEquals("RC-0042", candidateIds(caseId).get(0));
        assertEquals(reviewed, cases.get(caseId).getReviewRequest().recordId());
        assertEquals(1, alerts());                                     // the failed attempt left no alert behind
    }

    @Test
    void reMatchingLeavesACaseConfirmedInTheMeantime() {
        String caseId = fileMohammad();
        cases.search(caseId, null);
        String match = candidateIds(caseId).get(0);
        whileSearching(() -> cases.confirm(caseId, match));

        importFile(NEW_FILE);

        assertEquals(CaseStatus.CONFIRMED, cases.get(caseId).getStatus());
        assertFalse(candidateIds(caseId).contains("RC-0042"));
        assertEquals(0, alerts());
    }

    // ---------------------------------------------------------------- deleting a dataset meanwhile

    private String newFileId() {
        importFile(NEW_FILE);
        return jdbc.queryForObject("SELECT dataset_id FROM dataset WHERE file_name = ?", String.class, NEW_FILE);
    }

    /** The case lists nobody yet, so deleting does not touch it: only the search knows it is about to. */
    @Test
    void aSearchCannotAddSomeoneWhoWasJustDeleted() throws Exception {
        String dataset = newFileId();
        String caseId = fileMohammad();
        whileSearching(() -> deletion.delete(dataset));
        searchOverHttp(caseId).andExpect(status().isConflict());
        assertEquals(CaseStatus.OPEN, cases.get(caseId).getStatus());

        cases.search(caseId, null);                                    // trying again works, without the deleted people
        assertFalse(candidateIds(caseId).contains("RC-0042"));
    }

    @Test
    void deletingWaitsForASearchInProgressAndSeesWhatItFound() throws Exception {
        String dataset = newFileId();
        String caseId = fileMohammad();
        DeletionImpact impact = deleteDuring(dataset, () -> cases.search(caseId, null));
        assertEquals(List.of(caseId), impact.changedCases());
        assertFalse(candidateIds(caseId).contains("RC-0042"));
        assertTrue(cases.get(caseId).getHistory().stream().anyMatch(e -> e.text().startsWith(NEW_FILE + " was deleted")));
    }

    @Test
    void deletingWaitsForAConfirmationInProgressAndIsThenRefused() {
        String dataset = newFileId();
        String caseId = fileMohammad();
        cases.search(caseId, null);
        var e = assertThrows(ExecutionException.class, () -> deleteDuring(dataset, () -> cases.confirm(caseId, "RC-0042")));
        assertInstanceOf(DatasetConflictException.class, e.getCause());
        assertEquals("RC-0042", cases.get(caseId).getConfirmedMatch().recordId());
    }

    /** Starts deleting while the change is made but not yet committed, checks that it waits, then commits. */
    private DeletionImpact deleteDuring(String dataset, Runnable change) throws Exception {
        SecurityContext login = SecurityContextHolder.getContext();
        try (ExecutorService other = Executors.newSingleThreadExecutor()) {
            Future<DeletionImpact> deleted = otherTransaction.execute(tx -> {
                change.run();
                Future<DeletionImpact> f = other.submit(() -> {
                    SecurityContextHolder.setContext(login);
                    return deletion.delete(dataset);
                });
                assertThrows(TimeoutException.class, () -> f.get(700, TimeUnit.MILLISECONDS), "deleting must wait");
                return f;
            });
            return deleted.get(20, TimeUnit.SECONDS);
        }
    }
}
