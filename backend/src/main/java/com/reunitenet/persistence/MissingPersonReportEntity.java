package com.reunitenet.persistence;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A family's report. Converts to and from the domain MissingPersonReport. */
@Entity
@Table(name = "missing_person_report")
public class MissingPersonReportEntity {
    @Id
    private String reportId;
    private String fullName;
    private Integer age;                          // null = unknown

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private String lastKnownLocation;
    private String description;
    private String photoPath;
    private String lastSeenRegion;
    private String incidentId;
    private String reporterName;
    private String reporterPhone;
    private String reporterEmail;
    private String relationship;
    private String siblingOfCase;                 // case this report was cloned from, or null
    private Instant dateReported;

    protected MissingPersonReportEntity() { }

    public static MissingPersonReportEntity from(MissingPersonReport r) {
        MissingPersonReportEntity e = new MissingPersonReportEntity();
        PersonProfile p = r.profile();
        e.reportId = r.reportId();
        e.fullName = p.getFullName();
        e.age = p.getApproxAge() < 0 ? null : p.getApproxAge();
        e.gender = p.getGender();
        e.lastKnownLocation = p.getLastKnownLocation();
        e.description = p.getPhysicalDescription();
        e.photoPath = p.getPhotoPath();
        e.lastSeenRegion = r.lastSeenRegionId();
        e.incidentId = r.incidentId();
        e.reporterName = r.reporterName();
        e.reporterPhone = r.reporterPhone();
        e.reporterEmail = r.reporterEmail();
        e.relationship = r.relationship();
        e.siblingOfCase = r.siblingOfCaseId();
        e.dateReported = r.reportedAt();
        return e;
    }

    public MissingPersonReport toDomain() {
        PersonProfile p = new PersonProfile.Builder(fullName)
                .approxAge(age == null ? -1 : age)
                .gender(gender)
                .lastKnownLocation(lastKnownLocation)
                .physicalDescription(description)
                .photoPath(photoPath)
                .build();
        return new MissingPersonReport(reportId, p, reporterName, reporterPhone, reporterEmail, relationship,
                lastSeenRegion, incidentId, dateReported, siblingOfCase);
    }
}
