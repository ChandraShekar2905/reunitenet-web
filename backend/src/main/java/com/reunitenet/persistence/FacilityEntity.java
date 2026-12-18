package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A shelter, hospital or relief camp (seeded by Flyway V2). */
@Entity
@Table(name = "facility")
public class FacilityEntity {
    @Id
    private String facilityId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)     // facility.region_id -> region
    @JoinColumn(name = "region_id")
    private RegionEntity region;

    private String name;
    private String type;
    private String city;
    private String state;
    private Double latitude;
    private Double longitude;
    private Integer capacity;

    protected FacilityEntity() { }

    public String getFacilityId()  { return facilityId; }
    public RegionEntity getRegion(){ return region; }
    public String getName()        { return name; }
    public String getType()        { return type; }
    public String getCity()        { return city; }
    public String getState()       { return state; }
    public Double getLatitude()    { return latitude; }
    public Double getLongitude()   { return longitude; }
    public Integer getCapacity()   { return capacity; }
}
