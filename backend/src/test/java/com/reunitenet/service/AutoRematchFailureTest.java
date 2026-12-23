package com.reunitenet.service;

import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.importer.ImportService;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.model.Gender;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The listener runs after the import commits, so a broken search cannot lose the imported survivors. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = {"IMPORT_DATA", "FILE_REPORT"})
class AutoRematchFailureTest {
    @MockitoBean
    private RegionWideningSearch search;                  // replaces the real bean in this test's context

    private final ImportService imports;
    private final CaseService cases;
    private final JdbcTemplate jdbc;

    @Autowired
    AutoRematchFailureTest(ImportService imports, CaseService cases, JdbcTemplate jdbc) {
        this.imports = imports;
        this.cases = cases;
        this.jdbc = jdbc;
    }

    @AfterEach
    void cleanUp() { TestData.deleteCasesAndSurvivors(jdbc); }

    @Test
    void theImportIsKeptWhenReMatchingFails() {
        when(search.search(any(), any(), any(), any())).thenThrow(new IllegalStateException("search is broken"));
        cases.fileReport(TestData.person("Mohammad Rahman", 10, Gender.MALE, "", ""), "Aisha", null, null, null, null, null);
        String file = "btr_redcross_camp.txt";

        var result = assertDoesNotThrow(() -> imports.importFile(file, TestData.sampleFile(file), null));

        verify(search).search(any(), any(), any(), any());                // the listener did run, and failed
        assertTrue(result.recordsAdded() > 0);
        assertEquals(result.recordsAdded(), jdbc.queryForObject("SELECT count(*) FROM survivor_record", Integer.class));
    }
}
