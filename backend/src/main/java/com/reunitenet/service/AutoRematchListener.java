package com.reunitenet.service;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.importer.DatasetImported;
import com.reunitenet.matching.Region;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.persistence.CaseStore;
import com.reunitenet.persistence.RegistryReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * Observer pattern - concrete observer (port of the legacy AutoRematchObserver). After every import it searches
 * again for each active case and raises an alert when someone from the new file is a possible match.
 * ImportService does not know this class exists: Spring calls it because of the annotation.
 */
@Component
public class AutoRematchListener {
    private static final Logger log = LoggerFactory.getLogger(AutoRematchListener.class);
    private static final int ATTEMPTS = 3;

    private final CaseStore store;
    private final RegistryReader registry;
    private final CaseRematcher rematcher;

    public AutoRematchListener(CaseStore store, RegistryReader registry, CaseRematcher rematcher) {
        this.store = store;
        this.registry = registry;
        this.rematcher = rematcher;
    }

    /**
     * AFTER_COMMIT: runs only once the import is safely stored, so a failure here is logged and never undoes it.
     * NOT_SUPPORTED: steps out of the import's finished transaction; each case then gets a transaction of its own.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void onDatasetImported(DatasetImported event) {
        List<String> active = store.findAll().stream().filter(ReunificationCase::isActive)
                .map(ReunificationCase::getCaseId).toList();
        if (active.isEmpty()) return;
        List<Region> regions = registry.regions();
        List<SurvivorRecord> survivors = registry.survivors();
        for (String caseId : active) rematch(caseId, event, regions, survivors);
    }

    /** Someone may change the case while it is being re-matched: then try again with their change included. */
    private void rematch(String caseId, DatasetImported event, List<Region> regions, List<SurvivorRecord> survivors) {
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                rematcher.rematch(caseId, event, regions, survivors);
                return;
            } catch (OptimisticLockingFailureException e) {
                log.info("{} changed during re-match (attempt {} of {})", caseId, attempt, ATTEMPTS);
            }
        }
        log.warn("Gave up re-matching {} after importing {}", caseId, event.fileName());
    }
}
