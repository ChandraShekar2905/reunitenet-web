package com.reunitenet.web;

import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static com.reunitenet.TestData.as;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The seeded (Flyway V2) regions and incidents, readable by every role. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReferenceControllerTest {
    private final MockMvc mvc;

    @Autowired
    ReferenceControllerTest(MockMvc mvc) { this.mvc = mvc; }

    @Test
    void volunteersCanReadRegionsAndIncidents() throws Exception {
        mvc.perform(get("/api/reference").with(as(Role.VOLUNTEER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regions", hasSize(5)))
                .andExpect(jsonPath("$.regions[*].regionId", hasItem("TX-GULF")))
                .andExpect(jsonPath("$.incidents[*].incidentId", hasItem("HCP-EXPL")));
    }

    @Test
    void requiresSignIn() throws Exception {
        mvc.perform(get("/api/reference")).andExpect(status().isUnauthorized());
    }
}
