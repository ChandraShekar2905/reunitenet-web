package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.reunitenet.TestData.as;
import static com.reunitenet.TestData.sampleFile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Map data: the nine seeded facilities, with survivor counts that follow imports. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class FacilityControllerTest {
    private final MockMvc mvc;

    @Autowired
    FacilityControllerTest(MockMvc mvc) { this.mvc = mvc; }

    private int galvestonSurvivors() throws Exception {
        String body = mvc.perform(get("/api/facilities").with(as(Role.VOLUNTEER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$[?(@.facilityId == 'GLV-ICS')].latitude").value(29.301))
                .andReturn().getResponse().getContentAsString();
        List<Integer> counts = JsonPath.read(body, "$[?(@.facilityId == 'GLV-ICS')].survivors");
        return counts.getFirst();
    }

    @Test
    void survivorCountsFollowImports() throws Exception {
        int before = galvestonSurvivors();
        var file = new MockMultipartFile("file", "glv_island_shelter.csv", "text/csv",
                sampleFile("glv_island_shelter.csv").getBytes(StandardCharsets.UTF_8));
        String result = mvc.perform(multipart("/api/imports").file(file).with(as(Role.ADMIN)))
                .andReturn().getResponse().getContentAsString();
        int added = JsonPath.read(result, "$.recordsAdded");

        assertThat(added).isPositive();                  // rolled back after each test, so the file is new
        assertThat(galvestonSurvivors()).isEqualTo(before + added);
    }

    @Test
    void requiresSignIn() throws Exception {
        mvc.perform(get("/api/facilities")).andExpect(status().isUnauthorized());
    }
}
