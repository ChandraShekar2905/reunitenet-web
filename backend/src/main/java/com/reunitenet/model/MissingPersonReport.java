package com.reunitenet.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A family's report about a missing loved one.
 * lastSeenRegionId is where the place-based search starts (null = anywhere);
 * incidentId is an optional tag that never excludes anyone (null = unknown).
 */
public record MissingPersonReport(String reportId, PersonProfile profile, String reporterName, String reporterPhone,
                                  String reporterEmail, String relationship, String lastSeenRegionId,
                                  String incidentId, LocalDate dateReported) {

    public MissingPersonReport {
        Objects.requireNonNull(reportId, "reportId");
        Objects.requireNonNull(profile, "profile");
        reporterPhone = reporterPhone == null ? "" : reporterPhone.trim();
        reporterEmail = reporterEmail == null ? "" : reporterEmail.trim();
        lastSeenRegionId = lastSeenRegionId == null || lastSeenRegionId.isBlank() ? null : lastSeenRegionId;
        incidentId = incidentId == null || incidentId.isBlank() ? null : incidentId;
    }

    /** True when the missing person is a known minor. */
    public boolean isChild() {
        int age = profile.getApproxAge();
        return age >= 0 && age < 18;
    }

    /** Children, the elderly and anyone with medical needs are handled first. */
    public boolean isPriority() {
        int age = profile.getApproxAge();
        String d = profile.getPhysicalDescription().toLowerCase();
        return isChild() || age >= 70 || d.contains("medic") || d.contains("diabet") || d.contains("insulin")
                || d.contains("wheelchair") || d.contains("pregnan");
    }
}
