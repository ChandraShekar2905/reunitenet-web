package com.reunitenet.report;

import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.report.OperationStatistics.CaseLine;
import com.reunitenet.report.ReportRendererAPI.Fact;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Bridge pattern - refined abstraction: the operation's totals so far. The legacy app called this "daily statistics",
 * but it never counted a single day.
 */
public class OperationStatisticsReport extends AbstractReport {
    private final OperationStatistics s;
    private final Instant exportedAt;

    public OperationStatisticsReport(ReportRendererAPI renderer, OperationStatistics statistics, Instant exportedAt) {
        super(renderer);
        this.s = statistics;
        this.exportedAt = exportedAt;
    }

    @Override protected String getTitle()    { return "ReuniteNet operation statistics"; }
    @Override protected String getSubtitle() { return "Totals so far | exported " + time(exportedAt); }

    @Override
    protected void writeBody() {
        out.heading("Overview");
        List<Fact> overview = new ArrayList<>(List.of(
                new Fact("Survivors registered", String.valueOf(s.survivors())),
                new Fact("Datasets imported", String.valueOf(s.datasets())),
                new Fact("Cases filed", String.valueOf(s.totalCases()))));
        for (CaseStatus status : CaseStatus.values())
            overview.add(new Fact("Cases: " + status.getLabel(), String.valueOf(s.casesWith(status))));
        overview.add(new Fact("Reviews waiting", String.valueOf(s.reviewsWaiting())));
        out.facts(overview);

        out.heading("Survivors by region");
        if (s.regions().isEmpty()) out.paragraph("No survivors registered yet.");
        else out.table(List.of("Region", "Facilities", "Survivors"), s.regions().stream()
                .map(r -> List.of(r.region(), String.valueOf(r.facilities()), String.valueOf(r.survivors()))).toList());

        out.heading("Survivors by incident");
        if (s.incidents().isEmpty()) out.paragraph("No survivors registered yet.");
        else out.table(List.of("Incident", "Survivors"), s.incidents().stream()
                .map(i -> List.of(i.incident() == null ? "Not given" : i.incident(), String.valueOf(i.survivors()))).toList());

        out.heading("Cases");
        List<CaseLine> lines = s.newestCases();
        if (lines.isEmpty()) {
            out.paragraph("No cases yet.");
            return;
        }
        if (lines.size() < s.totalCases()) out.paragraph("The newest " + lines.size() + " of " + s.totalCases() + " cases.");
        out.table(List.of("Case", "Missing person", "Status", "Found at"), lines.stream()
                .map(c -> List.of(c.caseId(), c.fullName(), c.status().getLabel(), orDash(c.foundAt()))).toList());
    }
}
