package com.reunitenet.service;

import com.reunitenet.audit.ActionPerformed;
import com.reunitenet.audit.ActionType;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.persistence.AuditEntryRepository;
import com.reunitenet.persistence.CaseStore;
import com.reunitenet.persistence.IncidentEntity;
import com.reunitenet.persistence.IncidentRepository;
import com.reunitenet.persistence.RegionEntity;
import com.reunitenet.persistence.RegionRepository;
import com.reunitenet.report.AbstractReport;
import com.reunitenet.report.AuditTrailReport;
import com.reunitenet.report.CaseSummaryReport;
import com.reunitenet.report.OperationStatisticsReport;
import com.reunitenet.report.ReportFormat;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Downloads. Joins a report kind to a file format (Bridge) and records the export in the audit trail,
 * because the file takes personal details out of the system.
 */
@Service
@Transactional
public class ReportExportService {
    /** Enough for any real download, and keeps one request from loading an endless table into memory. */
    static final int MAX_ROWS = 5000;

    private final CaseStore store;
    private final RegionRepository regions;
    private final IncidentRepository incidents;
    private final AuditEntryRepository audit;
    private final StatisticsReader statistics;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ReportExportService(CaseStore store, RegionRepository regions, IncidentRepository incidents,
                               AuditEntryRepository audit, StatisticsReader statistics,
                               ApplicationEventPublisher events, Clock clock) {
        this.store = store;
        this.regions = regions;
        this.incidents = incidents;
        this.audit = audit;
        this.statistics = statistics;
        this.events = events;
        this.clock = clock;
    }

    public record ReportFile(String fileName, ReportFormat format, byte[] content) { }

    @PreAuthorize("hasAuthority('EXPORT_REPORTS')")
    public ReportFile caseSummary(String caseId, ReportFormat format) {
        ReunificationCase c = store.find(caseId).orElseThrow(() -> new CaseNotFoundException(caseId));
        String regionId = c.getReport().lastSeenRegionId();
        String incidentId = c.getReport().incidentId();
        String region = regionId == null ? null : regions.findById(regionId).map(RegionEntity::getName).orElse(regionId);
        String incident = incidentId == null ? null : incidents.findById(incidentId).map(IncidentEntity::getName).orElse(incidentId);
        AbstractReport report = new CaseSummaryReport(format.newRenderer(), c, region, incident);
        return export(report, caseId + "-summary", format, caseId, "Export case summary of " + caseId);
    }

    @PreAuthorize("hasAuthority('EXPORT_REPORTS') and hasAuthority('VIEW_AUDIT')")
    public ReportFile auditTrail(ReportFormat format) {
        Page<AuditEntryEntity> newest = audit.findAllByOrderByAuditIdDesc(PageRequest.of(0, MAX_ROWS));
        AbstractReport report = new AuditTrailReport(format.newRenderer(), newest.getContent(), newest.getTotalElements(),
                clock.instant());
        return export(report, "audit-trail-" + today(), format, null, "Export audit trail");
    }

    /**
     * REPEATABLE_READ: all the counts come from one snapshot, so they add up even if an import commits halfway through.
     * (By default Postgres shows each query whatever is committed at that moment.)
     */
    @PreAuthorize("hasAuthority('EXPORT_REPORTS')")
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ReportFile operationStatistics(ReportFormat format) {
        AbstractReport report = new OperationStatisticsReport(format.newRenderer(), statistics.read(MAX_ROWS), clock.instant());
        return export(report, "operation-statistics-" + today(), format, null, "Export operation statistics");
    }

    private LocalDate today() { return LocalDate.now(clock.withZone(ZoneOffset.UTC)); }

    private ReportFile export(AbstractReport report, String name, ReportFormat format, String caseId, String action) {
        byte[] content = report.generate();
        events.publishEvent(new ActionPerformed(ActionType.EXPORT, caseId, action + " (" + format + ")"));
        return new ReportFile(name + "." + format.getExtension(), format, content);
    }
}
