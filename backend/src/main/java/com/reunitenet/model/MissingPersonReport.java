package com.reunitenet.model;

import java.time.Instant;
import java.util.Objects;

/**
 * A family's report about a missing loved one.
 * lastSeenRegionId is where the place-based search starts (null = anywhere);
 * incidentId is an optional tag that never excludes anyone (null = unknown);
 * siblingOfCaseId is the case this report was cloned from (null = not a sibling report).
 */
public record MissingPersonReport(String reportId, PersonProfile profile, String reporterName, String reporterPhone,
                                  String reporterEmail, String relationship, String lastSeenRegionId,
                                  String incidentId, Instant reportedAt, String siblingOfCaseId) {

    public MissingPersonReport {
        Objects.requireNonNull(reportId, "reportId");
        Objects.requireNonNull(profile, "profile");
        reporterPhone = reporterPhone == null ? "" : reporterPhone.trim();
        reporterEmail = reporterEmail == null ? "" : reporterEmail.trim();
        lastSeenRegionId = lastSeenRegionId == null || lastSeenRegionId.isBlank() ? null : lastSeenRegionId;
        incidentId = incidentId == null || incidentId.isBlank() ? null : incidentId;
    }

    /** An original report, not cloned from another case. */
    public MissingPersonReport(String reportId, PersonProfile profile, String reporterName, String reporterPhone,
                               String reporterEmail, String relationship, String lastSeenRegionId,
                               String incidentId, Instant reportedAt) {
        this(reportId, profile, reporterName, reporterPhone, reporterEmail, relationship, lastSeenRegionId,
                incidentId, reportedAt, null);
    }

    /**
     * Prototype: a new report for a missing brother or sister, copied from this one. The reporter, contacts,
     * relationship, region, last known location and incident are kept; the person's own details are the sibling's.
     * A record cannot be changed after it is built, so the copy gets its new values here instead of through setters.
     */
    public MissingPersonReport cloneForSibling(String newReportId, PersonProfile sibling, String ofCaseId, Instant at) {
        PersonProfile p = new PersonProfile.Builder(sibling.getFullName())
                .approxAge(sibling.getApproxAge())
                .gender(sibling.getGender())
                .lastKnownLocation(profile.getLastKnownLocation())
                .physicalDescription(sibling.getPhysicalDescription())
                .photoPath(sibling.getPhotoPath())
                .build();
        return new MissingPersonReport(newReportId, p, reporterName, reporterPhone, reporterEmail, relationship,
                lastSeenRegionId, incidentId, at, ofCaseId);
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
