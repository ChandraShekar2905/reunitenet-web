package com.reunitenet.service;

import com.reunitenet.persistence.FacilityCount;
import com.reunitenet.persistence.FacilityEntity;
import com.reunitenet.persistence.FacilityRepository;
import com.reunitenet.persistence.SurvivorRecordRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Facilities for the map, each with how many survivors are registered there right now. */
@Service
public class FacilityService {
    private final FacilityRepository facilities;
    private final SurvivorRecordRepository survivors;

    public FacilityService(FacilityRepository facilities, SurvivorRecordRepository survivors) {
        this.facilities = facilities;
        this.survivors = survivors;
    }

    public record FacilityWithCount(FacilityEntity facility, long survivors) { }

    /** Two queries in total, whatever the number of facilities: all facilities, then one GROUP BY count. */
    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<FacilityWithCount> facilitiesWithCounts() {
        Map<String, Long> counts = survivors.countByFacility().stream()
                .collect(Collectors.toMap(FacilityCount::getFacilityId, FacilityCount::getSurvivors));
        return facilities.findAllWithRegion().stream()
                .map(f -> new FacilityWithCount(f, counts.getOrDefault(f.getFacilityId(), 0L)))
                .sorted(Comparator.comparing(fc -> fc.facility().getName()))
                .toList();
    }
}
