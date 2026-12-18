package com.reunitenet.web;

import java.util.List;

/** Body of GET /api/reference: what the report form offers in its region and incident pickers. */
public record ReferenceData(List<RegionOption> regions, List<IncidentOption> incidents) {
    public record RegionOption(String regionId, String name, String state) { }
    public record IncidentOption(String incidentId, String name, String type) { }
}
