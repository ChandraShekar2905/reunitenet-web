package com.reunitenet.web;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import com.reunitenet.persistence.DatasetRepository;
import com.reunitenet.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static com.reunitenet.TestData.as;
import static com.reunitenet.TestData.sampleFile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/imports against a real Postgres. Each test runs in a transaction that is rolled back afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class ImportControllerTest {
    private final MockMvc mockMvc;
    private final DatasetRepository datasets;

    @Autowired
    ImportControllerTest(MockMvc mockMvc, DatasetRepository datasets) {
        this.mockMvc = mockMvc;
        this.datasets = datasets;
    }

    private ResultActions upload(String fileName, String content) throws Exception {
        return mockMvc.perform(multipart("/api/imports")
                .file(new MockMultipartFile("file", fileName, "text/plain", content.getBytes(StandardCharsets.UTF_8)))
                .with(as(Role.COORDINATOR)));
    }

    @Test
    void importingAFacilityFileCreatesADataset() throws Exception {
        String body = upload("btr_redcross_camp.txt", sampleFile("btr_redcross_camp.txt"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.datasetId").value(startsWith("DS-")))
                .andExpect(jsonPath("$.format").value("LEGACY_TXT"))
                .andExpect(jsonPath("$.facilityId").value("BTR-RCC"))
                .andExpect(jsonPath("$.recordsAdded").value(12))
                .andExpect(jsonPath("$.duplicatesSkipped").value(0))
                .andReturn().getResponse().getContentAsString();
        String datasetId = JsonPath.read(body, "$.datasetId");
        assertEquals("coordinator", datasets.findById(datasetId).orElseThrow().getImportedBy());   // from the token
    }

    @Test
    void duplicateImportsAreIgnored() throws Exception {
        String csv = sampleFile("glv_island_shelter.csv");
        upload("glv_island_shelter.csv", csv).andExpect(status().isCreated());
        upload("glv_island_shelter.csv", csv)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datasetId").doesNotExist())
                .andExpect(jsonPath("$.recordsAdded").value(0))
                .andExpect(jsonPath("$.duplicatesSkipped").value(8));
    }

    @Test
    void recentImportsAreListedNewestFirst() throws Exception {
        upload("btr_redcross_camp.txt", sampleFile("btr_redcross_camp.txt"));
        upload("glv_island_shelter.csv", sampleFile("glv_island_shelter.csv"));
        upload("glv_island_shelter.csv", sampleFile("glv_island_shelter.csv"));      // nothing new, so not listed
        mockMvc.perform(get("/api/imports").with(as(Role.COORDINATOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fileName", contains("glv_island_shelter.csv", "btr_redcross_camp.txt")))
                .andExpect(jsonPath("$[0].facilityName").value("Galveston Island Community Shelter"))
                .andExpect(jsonPath("$[0].recordsAdded").value(8))
                .andExpect(jsonPath("$[0].importedBy").value("coordinator"))
                .andExpect(jsonPath("$[0].importedAt").isNotEmpty());
        mockMvc.perform(get("/api/imports").with(as(Role.VOLUNTEER))).andExpect(status().isForbidden());
    }

    @Test
    void olderFilesAreLinkedToTheirFacilityByName() throws Exception {
        upload("old.csv", "# facility: Capitol Fairgrounds Shelter\n"
                + "shelter_id,full_name,age,sex,found_at,description,photo,registered\n"
                + "OLD-1,Sara Ahmadi,8,F,Old Town,blue bag,,2026-11-13\n")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.facilityId").value("SAC-CFS"));
    }

    @Test
    void unsupportedFormatIsABadRequest() throws Exception {
        upload("people.json", "[]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(startsWith("Unsupported facility format")));
    }

    @Test
    void unreadableContentIsABadRequest() throws Exception {
        upload("bad.csv", "# facility-id: HOU-BCC\nshelter_id,full_name,age,sex,found_at,description,photo,registered\n"
                + "X-1,Ana Diaz,8,F,Here,notes,,not-a-date\n")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownFacilityIsRejectedAndNothingIsStored() throws Exception {
        upload("denver.csv", "# facility: Denver Arena Shelter\n# facility-id: DEN-ARN\n"
                + "shelter_id,full_name,age,sex,found_at,description,photo,registered\n"
                + "DEN-1,Ana Diaz,8,F,Here,notes,,2026-11-13\n")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(startsWith("Unknown facility DEN-ARN")));
    }
}
