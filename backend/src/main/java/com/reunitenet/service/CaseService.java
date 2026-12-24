package com.reunitenet.service;

import com.reunitenet.audit.ActionPerformed;
import com.reunitenet.audit.ActionType;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.matching.SearchMode;
import com.reunitenet.matching.SearchOutcome;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.PersonProfile;
import com.reunitenet.notification.CaseStatusChanged;
import com.reunitenet.persistence.CaseStore;
import com.reunitenet.persistence.IncidentRepository;
import com.reunitenet.persistence.RegionRepository;
import com.reunitenet.persistence.RegistryReader;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.function.Consumer;

/**
 * The case use cases (the web version of the legacy ReunificationFacade's case methods).
 * Each method is one transaction: load the case, let its State decide, save it, and publish what was done
 * (the audit trail and the e-mails to families listen).
 */
@Service
@Transactional
public class CaseService {
    private final CaseStore store;
    private final RegistryReader registry;
    private final RegionWideningSearch search;
    private final RegionRepository regions;
    private final IncidentRepository incidents;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public CaseService(CaseStore store, RegistryReader registry, RegionWideningSearch search,
                       RegionRepository regions, IncidentRepository incidents, Clock clock,
                       ApplicationEventPublisher events) {
        this.store = store;
        this.registry = registry;
        this.search = search;
        this.regions = regions;
        this.incidents = incidents;
        this.clock = clock;
        this.events = events;
    }

    /** Files a family's report and opens its case (status Open). */
    @PreAuthorize("hasAuthority('FILE_REPORT')")
    public ReunificationCase fileReport(PersonProfile profile, String reporterName, String reporterPhone,
                                        String reporterEmail, String relationship, String lastSeenRegionId,
                                        String incidentId) {
        if (lastSeenRegionId != null && !regions.existsById(lastSeenRegionId))
            throw new UnknownReferenceException("region", lastSeenRegionId);
        if (incidentId != null && !incidents.existsById(incidentId))
            throw new UnknownReferenceException("incident", incidentId);
        long n = store.nextNumber();
        MissingPersonReport report = new MissingPersonReport("RPT-" + n, profile, reporterName, reporterPhone,
                reporterEmail, relationship, lastSeenRegionId, incidentId, clock.instant());
        ReunificationCase c = new ReunificationCase("CASE-" + n, report, clock);
        store.create(c);
        done(c, ActionType.REPORT, "File report for " + profile.getFullName() + " (" + c.getCaseId() + ")");
        return c;
    }

    /**
     * Prototype: opens a case for a missing brother or sister, with a report cloned from an existing case's.
     * Two cases change in one transaction: the new case and the original's history line are saved together or not at all.
     */
    @PreAuthorize("hasAuthority('FILE_REPORT')")
    public ReunificationCase fileSiblingReport(String originalCaseId, PersonProfile sibling) {
        ReunificationCase original = get(originalCaseId);
        long n = store.nextNumber();
        MissingPersonReport report = original.getReport()
                .cloneForSibling("RPT-" + n, sibling, originalCaseId, clock.instant());
        ReunificationCase c = new ReunificationCase("CASE-" + n, report, clock);
        original.linkSibling(c);
        store.create(c);
        store.save(original);
        done(c, ActionType.REPORT, "File sibling report for " + sibling.getFullName() + " (" + c.getCaseId() + ", sibling of " + originalCaseId + ")");
        return c;
    }

    /** Place-based search for a case; the results become its candidates. Mode defaults to child-priority for minors. */
    @PreAuthorize("hasAuthority('SEARCH_MATCHES')")
    public CaseSearch search(String caseId, SearchMode mode) {
        ReunificationCase c = get(caseId);
        SearchMode m = mode != null ? mode : SearchMode.defaultFor(c.getReport());
        SearchOutcome outcome = search.search(c.getReport(), m, registry.regions(), registry.survivors());
        c.onMatchFound(outcome.results());                  // State: may refuse (e.g. a confirmed case)
        store.save(c);
        done(c, ActionType.SEARCH, m.getLabel() + " for " + caseId);
        return new CaseSearch(outcome, c);
    }

    @PreAuthorize("hasAuthority('CONFIRM_MATCH')")
    public ReunificationCase confirm(String caseId, String recordId) {
        return change(caseId, c -> c.confirmMatch(recordId), ActionType.DECISION, "Confirm match " + recordId + " for " + caseId);
    }

    @PreAuthorize("hasAuthority('REJECT_MATCH')")
    public ReunificationCase reject(String caseId) {
        return change(caseId, ReunificationCase::rejectMatch, ActionType.DECISION, "Reject candidates for " + caseId);
    }

    @PreAuthorize("hasAuthority('REQUEST_REVIEW')")
    public ReunificationCase requestReview(String caseId, String recordId, String requestedBy) {
        return change(caseId, c -> c.requestReview(recordId, requestedBy), ActionType.REVIEW,
                "Request review of " + recordId + " for " + caseId);
    }

    @PreAuthorize("hasAuthority('MARK_REUNITED')")
    public ReunificationCase markReunited(String caseId) {
        return change(caseId, ReunificationCase::markReunited, ActionType.DECISION, "Mark " + caseId + " reunited");
    }

    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public ReunificationCase get(String caseId) {
        return store.find(caseId).orElseThrow(() -> new CaseNotFoundException(caseId));
    }

    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<ReunificationCase> list() {
        return store.findAll();
    }

    private ReunificationCase change(String caseId, Consumer<ReunificationCase> action, ActionType type,
                                     String description) {
        ReunificationCase c = get(caseId);
        CaseStatus before = c.getStatus();
        action.accept(c);                                   // the State validates and transitions, or throws
        store.save(c);
        done(c, type, description);
        if (c.getStatus() != before)
            events.publishEvent(new CaseStatusChanged(caseId, c.getStatus(), c.getReport()));
        return c;
    }

    private void done(ReunificationCase c, ActionType type, String description) {
        events.publishEvent(new ActionPerformed(type, c.getCaseId(), description));
    }
}
