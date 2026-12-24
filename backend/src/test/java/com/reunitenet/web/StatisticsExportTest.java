package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestData;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.importer.ImportService;
import com.reunitenet.security.Role;
import jakarta.persistence.EntityManager;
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

import java.util.List;

import static com.reunitenet.TestData.as;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** GET /api/statistics/export: the operation's totals, counted by the database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class StatisticsExportTest {
    private final MockMvc mvc;
    private final ImportService imports;
    private final EntityManager em;

    @Autowired
    StatisticsExportTest(MockMvc mvc, ImportService imports, EntityManager em) {
        this.mvc = mvc;
        this.imports = imports;
        this.em = em;
    }

    private ResultActions export(Role role, String format) throws Exception {
        return mvc.perform(get("/api/statistics/export?format=" + format).with(as(role)));
    }

    private String csv() throws Exception {
        return export(Role.COORDINATOR, "CSV").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String postAs(Role role, String url, String json) throws Exception {
        String body = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json).with(as(role)))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        em.flush();                               // each request ends its own persistence context, as it would for real
        em.clear();
        return body;
    }

    private String file(String name, String regionId) throws Exception {
        return JsonPath.read(postAs(Role.VOLUNTEER, "/api/reports", """
                {"fullName": "%s", "age": 10, "gender": "M", "reporterName": "Aisha Rahman", "description": "red jacket",
                 "lastKnownLocation": "Harrisburg, Houston", "lastSeenRegionId": "%s", "incidentId": "HCP-EXPL"}"""
                .formatted(name, regionId)), "$.caseId");
    }

    private void search(String caseId) throws Exception {
        postAs(Role.COORDINATOR, "/api/matches/search", "{\"caseId\": \"" + caseId + "\"}");
    }

    @Test
    @WithMockUser(authorities = "IMPORT_DATA")      // for the direct service calls; each request brings its own user
    void theNumbersMatchTheImportedFilesAndTheCases() throws Exception {
        for (String f : List.of("btr_redcross_camp.txt", "hou_st_marys_hospital.xml", "hou_bayou_city_shelter.csv"))
            imports.importFile(f, TestData.sampleFile(f), null);
        String open = file("Nobody Known", "TX-GULF");
        String waiting = file("Mohammad Rahman", "TX-GULF");
        String confirmed = file("Muhammed Rahman", "TX-GULF");
        search(waiting);
        postAs(Role.VOLUNTEER, "/api/cases/" + waiting + "/review-request", "{\"recordId\": \"RC-0042\"}");
        search(confirmed);
        postAs(Role.COORDINATOR, "/api/cases/" + confirmed + "/confirm", "{\"recordId\": \"RC-0042\"}");

        assertThat(csv()).contains(
                "Survivors registered,36\r\n", "Datasets imported,3\r\n", "Cases filed,3\r\n",
                "Cases: Open,1\r\n", "Cases: Possible Match,1\r\n", "Cases: Confirmed,1\r\n", "Cases: Reunited,0\r\n",
                "Reviews waiting,1\r\n",
                "Texas Gulf Coast,2,24\r\n", "Southeast Louisiana,1,12\r\n",
                "Hurricane Delta,19\r\n", "Harbor Chemical Plant Explosion,15\r\n", "Not given,2\r\n",
                confirmed + ",Muhammed Rahman,Confirmed,Red Cross Relief Camp - Baton Rouge\r\n",
                waiting + ",Mohammad Rahman,Possible Match,-\r\n",
                open + ",Nobody Known,Open,-\r\n");
    }

    @Test
    void anEmptyOperationStillExports() throws Exception {
        assertThat(csv()).contains("Survivors registered,0\r\n", "Cases filed,0\r\n", "No survivors registered yet.", "No cases yet.");
    }

    @Test
    void itDownloadsInEveryFormatAndIsAudited() throws Exception {
        export(Role.COORDINATOR, "HTML").andExpect(status().isOk()).andExpect(content().string(startsWith("<!DOCTYPE html>")));
        export(Role.ADMIN, "PDF").andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        matchesPattern("attachment; filename=\"operation-statistics-\\d{4}-\\d\\d-\\d\\d\\.pdf\"")));
        mvc.perform(get("/api/audit").with(as(Role.ADMIN)))
                .andExpect(jsonPath("$.entries[0].description").value("Export operation statistics (PDF)"))
                .andExpect(jsonPath("$.entries[0].username").value("admin"));
    }

    @Test
    void onlyCoordinatorsAndAdministratorsMayExport() throws Exception {
        export(Role.VOLUNTEER, "CSV").andExpect(status().isForbidden());
        mvc.perform(get("/api/statistics/export?format=CSV")).andExpect(status().isUnauthorized());
        export(Role.COORDINATOR, "DOCX").andExpect(status().isBadRequest());
    }
}
