package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FacilityRepository extends JpaRepository<FacilityEntity, String> {

    /** Derived query: Spring Data builds "where lower(name) = lower(?)" from the method name. */
    Optional<FacilityEntity> findByNameIgnoreCase(String name);

    /** Facilities with their region loaded in the same SQL query (no extra query per facility). */
    @Query("select f from FacilityEntity f join fetch f.region")
    List<FacilityEntity> findAllWithRegion();
}
