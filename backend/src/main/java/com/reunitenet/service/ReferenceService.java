package com.reunitenet.service;

import com.reunitenet.persistence.IncidentEntity;
import com.reunitenet.persistence.IncidentRepository;
import com.reunitenet.persistence.RegionEntity;
import com.reunitenet.persistence.RegionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lookup lists for forms: the regions and incidents a report can name. */
@Service
public class ReferenceService {
    private final RegionRepository regions;
    private final IncidentRepository incidents;

    public ReferenceService(RegionRepository regions, IncidentRepository incidents) {
        this.regions = regions;
        this.incidents = incidents;
    }

    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<RegionEntity> regions() { return regions.findAll(Sort.by("name")); }

    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<IncidentEntity> incidents() { return incidents.findAll(Sort.by("name")); }
}
