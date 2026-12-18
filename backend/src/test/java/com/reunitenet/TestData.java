package com.reunitenet;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;

import java.time.LocalDate;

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
                lastSeenRegionId, incidentId, LocalDate.of(2026, 11, 12));
    }

    public static SurvivorRecord survivor(String name, int age, String location, String description) {
        return survivor("S1", person(name, age, Gender.UNKNOWN, location, description), "F1", null);
    }

    public static SurvivorRecord survivor(String id, PersonProfile p, String facilityId, String incidentId) {
        return new SurvivorRecord(id, p, facilityId, facilityId + " facility", incidentId, LocalDate.of(2026, 11, 12));
    }
}
