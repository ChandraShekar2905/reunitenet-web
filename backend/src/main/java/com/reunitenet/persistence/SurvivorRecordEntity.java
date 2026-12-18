package com.reunitenet.persistence;

import com.reunitenet.model.Gender;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.model.SurvivorRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** A survivor row. Converts to and from the matching engine's SurvivorRecord. */
@Entity
@Table(name = "survivor_record")
public class SurvivorRecordEntity {
    @Id
    private String recordId;
    private String datasetId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facility_id")
    private FacilityEntity facility;

    private String incidentId;
    private String fullName;
    private Integer age;                         // null = unknown (the domain uses -1)

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private String foundAt;
    private String description;
    private String photoPath;
    private LocalDate registered;

    protected SurvivorRecordEntity() { }

    public static SurvivorRecordEntity from(SurvivorRecord r, FacilityEntity facility, String datasetId) {
        SurvivorRecordEntity e = new SurvivorRecordEntity();
        PersonProfile p = r.profile();
        e.recordId = r.recordId();
        e.datasetId = datasetId;
        e.facility = facility;
        e.incidentId = r.incidentId();
        e.fullName = p.getFullName();
        e.age = p.getApproxAge() < 0 ? null : p.getApproxAge();
        e.gender = p.getGender();
        e.foundAt = p.getLastKnownLocation();
        e.description = p.getPhysicalDescription();
        e.photoPath = p.getPhotoPath();
        e.registered = r.dateRegistered();
        return e;
    }

    /** Call inside a transaction: reads the lazy facility. */
    public SurvivorRecord toDomain() {
        PersonProfile p = new PersonProfile.Builder(fullName)
                .approxAge(age == null ? -1 : age)
                .gender(gender)
                .lastKnownLocation(foundAt)
                .physicalDescription(description)
                .photoPath(photoPath)
                .build();
        return new SurvivorRecord(recordId, p, facility.getFacilityId(), facility.getName(), incidentId, registered);
    }

    public String getRecordId()       { return recordId; }
    public String getDatasetId()      { return datasetId; }
    public FacilityEntity getFacility() { return facility; }
}
