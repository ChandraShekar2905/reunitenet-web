package com.reunitenet.report;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.report.ReportRendererAPI.Fact;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bridge pattern - refined abstraction: one case in full, with its candidates and history. */
public class CaseSummaryReport extends AbstractReport {
    private final ReunificationCase c;
    private final String regionName;
    private final String incidentName;

    /** The names behind the report's region and incident ids; null when unknown. */
    public CaseSummaryReport(ReportRendererAPI renderer, ReunificationCase c, String regionName, String incidentName) {
        super(renderer);
        this.c = c;
        this.regionName = regionName;
        this.incidentName = incidentName;
    }

    @Override protected String getTitle()    { return "Case summary - " + c.getCaseId(); }
    @Override protected String getSubtitle() {
        return c.getReport().profile().getFullName() + " | status: " + c.getStatus().getLabel();
    }

    @Override
    protected void writeBody() {
        MissingPersonReport r = c.getReport();
        PersonProfile p = r.profile();
        out.heading("Missing person");
        List<Fact> person = new ArrayList<>(List.of(
                new Fact("Name", p.getFullName()),
                new Fact("Age", p.getApproxAge() < 0 ? "-" : String.valueOf(p.getApproxAge())),
                new Fact("Gender", p.getGender().name().toLowerCase(Locale.ROOT)),
                new Fact("Last seen", orDash(p.getLastKnownLocation())),
                new Fact("Region", orDash(regionName)),
                new Fact("Incident", orDash(incidentName)),
                new Fact("Description", orDash(p.getPhysicalDescription()))));
        if (r.siblingOfCaseId() != null) person.add(new Fact("Sibling of", r.siblingOfCaseId()));
        out.facts(person);

        out.heading("Reported by");
        out.facts(List.of(
                new Fact("Name", orDash(r.reporterName())),
                new Fact("Relationship", orDash(r.relationship())),
                new Fact("Phone", orDash(r.reporterPhone())),
                new Fact("Email", orDash(r.reporterEmail())),
                new Fact("Filed", time(r.reportedAt()))));

        out.heading("Candidates");
        String confirmed = c.getConfirmedMatch() == null ? null : c.getConfirmedMatch().recordId();
        if (c.getCandidates().isEmpty()) out.paragraph("No candidates.");
        else out.table(List.of("Record", "Name", "Facility", "Score", "Decision"), c.getCandidates().stream()
                .map(m -> List.of(m.recordId(), m.survivor().profile().getFullName(), orDash(m.survivor().facilityName()),
                        m.scorePercent() + "%", m.recordId().equals(confirmed) ? "Confirmed" : "-"))
                .toList());

        out.heading("History");
        out.table(List.of("Time", "Event"), c.getHistory().stream().map(h -> List.of(time(h.at()), h.text())).toList());
    }
}
