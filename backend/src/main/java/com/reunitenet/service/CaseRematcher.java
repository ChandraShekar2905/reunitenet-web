package com.reunitenet.service;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.importer.DatasetImported;
import com.reunitenet.matching.Region;
import com.reunitenet.matching.RegionWideningSearch;
import com.reunitenet.matching.SearchMode;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.persistence.CaseStore;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Re-matches one case in one transaction, so a clash on one case can be retried without redoing the others.
 * A separate class because @Transactional works through Spring's proxy: a method called from inside its own
 * class skips the proxy and would get no transaction of its own.
 */
@Component
public class CaseRematcher {
    /** A new person must score at least this to be reported. */
    static final double ALERT_SCORE = 0.60;

    private final CaseStore store;
    private final RegionWideningSearch search;
    private final AlertService alerts;

    public CaseRematcher(CaseStore store, RegionWideningSearch search, AlertService alerts) {
        this.store = store;
        this.search = search;
        this.alerts = alerts;
    }

    /** Loads the case fresh, so a retry sees what the other person changed. */
    @Transactional
    public void rematch(String caseId, DatasetImported event, List<Region> regions, List<SurvivorRecord> survivors) {
        ReunificationCase c = store.find(caseId).filter(ReunificationCase::isActive).orElse(null);
        if (c == null) return;                                                     // confirmed in the meantime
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
