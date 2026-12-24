package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class ReportExportTest {
    private final MockMvc mvc;

    @Autowired
    ReportExportTest(MockMvc mvc) { this.mvc = mvc; }

    private ResultActions getAs(Role role, String url) throws Exception { return mvc.perform(get(url).with(as(role))); }

    private String fileReport() throws Exception {
        return JsonPath.read(mvc.perform(post("/api/reports").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName": "Mohammad Rahman", "reporterName": "Aisha Rahman", "lastSeenRegionId": "TX-GULF",
                         "incidentId": "HCP-EXPL"}""").with(as(Role.VOLUNTEER)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.caseId");
    }

    @Test
    void aCaseSummaryDownloadsAndIsAudited() throws Exception {
        String c = fileReport();
        getAs(Role.COORDINATOR, "/api/cases/" + c + "/export?format=CSV")
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + c + "-summary.csv\""))
                .andExpect(content().string(allOf(containsString("Mohammad Rahman"),
                        containsString("Region,Texas Gulf Coast"), containsString("Incident,Harbor Chemical Plant Explosion"))));
        getAs(Role.COORDINATOR, "/api/cases/" + c + "/export?format=HTML")
                .andExpect(content().contentType("text/html;charset=UTF-8"))
                .andExpect(content().string(startsWith("<!DOCTYPE html>")));
        getAs(Role.COORDINATOR, "/api/cases/" + c + "/export?format=PDF")
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().string(startsWith("%PDF-")));
        getAs(Role.ADMIN, "/api/audit")
                .andExpect(jsonPath("$.entries[0].description").value("Export case summary of " + c + " (PDF)"))
                .andExpect(jsonPath("$.entries[1].caseId").value(c));
    }

    @Test
    void theAuditTrailDownloads() throws Exception {
        String c = fileReport();
        getAs(Role.ADMIN, "/api/audit/export?format=CSV")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", matchesPattern("attachment; filename=\"audit-trail-\\d{4}-\\d\\d-\\d\\d\\.csv\"")))
                .andExpect(content().string(containsString("volunteer,VOLUNTEER," + c + ",File report for Mohammad Rahman (" + c + ")")));
    }

    @Test
    void badRequestsAreRefused() throws Exception {
        String c = fileReport();
        getAs(Role.COORDINATOR, "/api/cases/" + c + "/export?format=DOCX").andExpect(status().isBadRequest());
        getAs(Role.COORDINATOR, "/api/cases/" + c + "/export").andExpect(status().isBadRequest());
        getAs(Role.COORDINATOR, "/api/cases/CASE-999999/export?format=CSV").andExpect(status().isNotFound());
        getAs(Role.VOLUNTEER, "/api/cases/" + c + "/export?format=CSV").andExpect(status().isForbidden());
        getAs(Role.VOLUNTEER, "/api/audit/export?format=CSV").andExpect(status().isForbidden());
        mvc.perform(get("/api/audit/export?format=CSV")).andExpect(status().isUnauthorized());
    }
}
