package com.reunitenet.service;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.importer.DatasetImported;
import com.reunitenet.matching.Region;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.matching.SearchMode;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.persistence.CaseStore;
import com.reunitenet.persistence.RegistryReader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Observer pattern - concrete observer (port of the legacy AutoRematchObserver). After every import it searches
 * again for each active case and raises an alert when someone from the new file is a possible match.
 * ImportService does not know this class exists: Spring calls it because of the annotation.
 */
@Component
public class AutoRematchListener {
    /** A new person must score at least this to be reported. */
    static final double ALERT_SCORE = 0.60;

    private final CaseStore store;
    private final RegistryReader registry;
    private final RegionWideningSearch search;
    private final AlertService alerts;

    public AutoRematchListener(CaseStore store, RegistryReader registry, RegionWideningSearch search, AlertService alerts) {
        this.store = store;
        this.registry = registry;
        this.search = search;
        this.alerts = alerts;
    }

    /**
     * AFTER_COMMIT: runs only once the import is safely stored, so a failure here is logged and never undoes it.
     * REQUIRES_NEW: the import's transaction is already over, so this work needs one of its own.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onDatasetImported(DatasetImported event) {
        List<ReunificationCase> active = store.findAll().stream().filter(ReunificationCase::isActive).toList();
        if (active.isEmpty()) return;
        List<Region> regions = registry.regions();
        List<SurvivorRecord> survivors = registry.survivors();
        for (ReunificationCase c : active) rematch(c, event, regions, survivors);
    }

    private void rematch(ReunificationCase c, DatasetImported event, List<Region> regions, List<SurvivorRecord> survivors) {
        Set<String> known = c.getCandidates().stream().map(MatchResult::recordId).collect(Collectors.toSet());
        List<MatchResult> fresh = search.search(c.getReport(), SearchMode.defaultFor(c.getReport()), regions, survivors)
                .results().stream()                                                // best first
                .filter(m -> event.addedRecordIds().contains(m.recordId()) && !known.contains(m.recordId()))
                .filter(m -> m.totalScore() >= ALERT_SCORE)
                .toList();
        if (fresh.isEmpty()) return;

        MatchResult best = fresh.get(0);
        String found = fresh.size() + (fresh.size() == 1 ? " new possible match" : " new possible matches")
                + ", best " + best.survivor().profile().getFullName() + " at " + best.survivor().facilityName()
                + " (" + best.scorePercent() + "%)";
        c.addCandidates(fresh, "Auto re-match after importing " + event.fileName() + ": " + found);
        store.save(c);
        alerts.raise(c.getCaseId(), c.getReport().profile().getFullName() + ": " + found);
    }
}
