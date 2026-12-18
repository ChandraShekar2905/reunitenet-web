package com.reunitenet.persistence;

import com.reunitenet.matching.Region;
import com.reunitenet.model.SurvivorRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Loads what the matching engine searches over, converted from entities to domain objects. */
@Service
@Transactional(readOnly = true)
public class RegistryReader {
    private final RegionRepository regions;
    private final FacilityRepository facilities;
    private final SurvivorRecordRepository survivors;

    public RegistryReader(RegionRepository regions, FacilityRepository facilities, SurvivorRecordRepository survivors) {
        this.regions = regions;
        this.facilities = facilities;
        this.survivors = survivors;
    }

    public List<Region> regions() {
        Map<String, Set<String>> facilityIdsByRegion = facilities.findAllWithRegion().stream()
                .collect(Collectors.groupingBy(f -> f.getRegion().getRegionId(),
                        Collectors.mapping(FacilityEntity::getFacilityId, Collectors.toSet())));
        return regions.findAll().stream()
                .map(r -> new Region(r.getRegionId(), r.getName(), r.getLatitude(), r.getLongitude(),
                        facilityIdsByRegion.getOrDefault(r.getRegionId(), Set.of())))
                .toList();
    }

    public List<SurvivorRecord> survivors() {
        return survivors.findAllWithFacility().stream().map(SurvivorRecordEntity::toDomain).toList();
    }
}
