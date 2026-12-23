package com.reunitenet.audit;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.model.Gender;
import com.reunitenet.persistence.AuditEntryRepository;
import com.reunitenet.service.CaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** The audit entry shares the action's transaction, so an action that can't be recorded does not happen. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = "FILE_REPORT")
class AuditFailureTest {
    @MockitoBean
    private AuditEntryRepository entries;

    private final CaseService cases;
    private final JdbcTemplate jdbc;

    @Autowired
    AuditFailureTest(CaseService cases, JdbcTemplate jdbc) {
        this.cases = cases;
        this.jdbc = jdbc;
    }

    @AfterEach
    void cleanUp() { TestData.deleteCasesAndSurvivors(jdbc); }

    @Test
    void anActionThatCannotBeRecordedIsUndone() {
        when(entries.save(any())).thenThrow(new IllegalStateException("audit is broken"));
        assertThrows(IllegalStateException.class, () -> cases.fileReport(
                TestData.person("Mohammad Rahman", 10, Gender.MALE, "", ""), "Aisha", null, null, null, null, null));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM reunification_case", Integer.class));
    }
}
