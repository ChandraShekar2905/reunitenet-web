package com.reunitenet.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A person registered at a shelter, hospital or relief camp.
 * incidentId is a tag only and may be null (unknown).
 */
public record SurvivorRecord(String recordId, PersonProfile profile, String facilityId, String facilityName,
                             String incidentId, LocalDate dateRegistered) {

    public SurvivorRecord {                     // compact constructor: validates / normalises the fields
        Objects.requireNonNull(recordId, "recordId");
        Objects.requireNonNull(profile, "profile");
        incidentId = incidentId == null || incidentId.isBlank() ? null : incidentId.trim();
    }
}
