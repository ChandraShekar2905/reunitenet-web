package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** An incident tag. Known incidents are seeded; tags first seen in an import are added with no type. */
@Entity
@Table(name = "incident")
public class IncidentEntity {
    @Id
    private String incidentId;
    private String name;
    private String type;
    private String category;
    private LocalDate date;

    protected IncidentEntity() { }

    /** An incident only known by the tag a facility used. */
    public static IncidentEntity unclassified(String incidentId) {
        IncidentEntity e = new IncidentEntity();
        e.incidentId = incidentId;
        e.name = incidentId;
        return e;
    }

    public String getIncidentId() { return incidentId; }
    public String getName()       { return name; }
    public String getType()       { return type; }
    public String getCategory()   { return category; }
    public LocalDate getDate()    { return date; }
}
