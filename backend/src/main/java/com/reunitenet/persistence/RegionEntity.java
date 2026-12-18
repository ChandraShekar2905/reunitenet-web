package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A row of the region table (seeded by Flyway V2). */
@Entity
@Table(name = "region")
public class RegionEntity {
    @Id
    private String regionId;
    private String name;
    private String state;
    private Double latitude;
    private Double longitude;

    protected RegionEntity() { }                // JPA needs a no-arg constructor

    public String getRegionId() { return regionId; }
    public String getName()     { return name; }
    public String getState()    { return state; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude(){ return longitude; }
}
