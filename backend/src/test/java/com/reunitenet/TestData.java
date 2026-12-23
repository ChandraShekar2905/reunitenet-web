package com.reunitenet;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.security.Role;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** Short ways to build reports and survivors in tests. */
public final class TestData {
    private TestData() { }

    public static PersonProfile person(String name, int age, Gender gender, String location, String description) {
        return new PersonProfile.Builder(name).approxAge(age).gender(gender)
                .lastKnownLocation(location).physicalDescription(description).build();
    }

    public static MissingPersonReport report(String name, int age, String location, String description) {
        return report(person(name, age, Gender.UNKNOWN, location, description), null, null);
    }

    public static MissingPersonReport report(PersonProfile p, String lastSeenRegionId, String incidentId) {
        return new MissingPersonReport("R1", p, "Reporter", "555", null, "Parent",
                lastSeenRegionId, incidentId, Instant.parse("2026-11-12T15:00:00Z"));
    }

    public static SurvivorRecord survivor(String name, int age, String location, String description) {
        return survivor("S1", person(name, age, Gender.UNKNOWN, location, description), "F1", null);
    }

    public static SurvivorRecord survivor(String id, PersonProfile p, String facilityId, String incidentId) {
        return new SurvivorRecord(id, p, facilityId, facilityId + " facility", incidentId, LocalDate.of(2026, 11, 12));
    }

    /**
     * Sends one MockMvc request as a signed-in demo user of this role, as if it carried a valid JWT
     * (sub = "coordinator", role claim, and that role's authorities).
     */
    public static RequestPostProcessor as(Role role) {
        String username = role.name().toLowerCase(Locale.ROOT);
        return jwt().jwt(j -> j.subject(username).claim("role", role.name())).authorities(role.authorities());
    }

    /** For tests that really commit: empties what they filled, so other tests sharing the database start clean. */
    public static void deleteCasesAndSurvivors(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE notification, review_request, match_result, reunification_case, missing_person_report, "
                + "survivor_record, deletion_request, dataset, audit_entry");
    }

    /** The nine legacy facility exports, copied to src/test/resources/sample-data. */
    public static final List<String> SAMPLE_FILES = List.of(
            "btr_redcross_camp.txt", "chi_lakeshore_hospital.xml", "glv_island_shelter.csv",
            "hou_bayou_city_shelter.csv", "hou_st_marys_hospital.xml", "nol_crescent_city_medical.xml",
            "pdx_coastal_center.csv", "sac_fairgrounds_shelter.csv", "sea_puget_sound_camp.txt");

    /** Content of one sample export, read from the test classpath. */
    public static String sampleFile(String name) {
        try (InputStream in = TestData.class.getResourceAsStream("/sample-data/" + name)) {
            if (in == null) throw new IllegalArgumentException("No sample file " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
