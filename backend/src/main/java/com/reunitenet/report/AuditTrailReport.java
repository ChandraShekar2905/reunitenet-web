package com.reunitenet.report;

import com.reunitenet.persistence.AuditEntryEntity;

import java.time.Instant;
import java.util.List;

/** Bridge pattern - refined abstraction: who did what and when, newest first. */
public class AuditTrailReport extends AbstractReport {
    private final List<AuditEntryEntity> entries;
    private final long total;
    private final Instant exportedAt;

    /** total may be more than entries.size() when only the newest are exported. */
    public AuditTrailReport(ReportRendererAPI renderer, List<AuditEntryEntity> entries, long total, Instant exportedAt) {
        super(renderer);
        this.entries = entries;
        this.total = total;
        this.exportedAt = exportedAt;
    }

    @Override protected String getTitle() { return "ReuniteNet audit trail"; }
    @Override protected String getSubtitle() {
        String count = entries.size() < total ? "newest " + entries.size() + " of " + total + " actions" : total + " actions";
        return count + " | exported " + time(exportedAt);
    }

    @Override
    protected void writeBody() {
        if (entries.isEmpty()) out.paragraph("Nothing recorded yet.");
        else out.table(List.of("Time", "User", "Role", "Case", "Action"), entries.stream()
                .map(e -> List.of(time(e.getAt()), e.getUsername(), orDash(e.getRole()), orDash(e.getCaseId()), e.getDescription()))
                .toList());
    }
}
