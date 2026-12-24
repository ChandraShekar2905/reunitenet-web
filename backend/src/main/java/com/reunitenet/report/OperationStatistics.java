package com.reunitenet.report;

import com.reunitenet.casestate.CaseStatus;

import java.util.List;

/**
 * The whole operation in numbers. The nested records double as "DTO projections": a repository query fills them
 * directly ("select new ..."), so only counts leave the database, never thousands of survivor entities.
 */
public record OperationStatistics(long datasets, long reviewsWaiting, List<StatusCount> cases, List<RegionCount> regions,
                                  List<IncidentCount> incidents, List<CaseLine> newestCases) {

    public record StatusCount(CaseStatus status, long cases) { }
    public record RegionCount(String region, long facilities, long survivors) { }

    /** incident is null for survivors whose facility gave no incident. */
    public record IncidentCount(String incident, long survivors) { }

    /** foundAt is the confirmed survivor's facility, or null before a match is confirmed. */
    public record CaseLine(String caseId, String fullName, CaseStatus status, String foundAt) { }

    public long survivors()  { return regions.stream().mapToLong(RegionCount::survivors).sum(); }
    public long totalCases() { return cases.stream().mapToLong(StatusCount::cases).sum(); }

    /** GROUP BY returns no row for a status without cases, so that means 0. */
    public long casesWith(CaseStatus status) {
        return cases.stream().filter(c -> c.status() == status).mapToLong(StatusCount::cases).sum();
    }
}
