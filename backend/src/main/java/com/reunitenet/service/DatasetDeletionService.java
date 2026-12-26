package com.reunitenet.service;

import com.reunitenet.audit.ActionPerformed;
import com.reunitenet.audit.ActionType;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.InvalidTransitionException;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.persistence.CaseStore;
import com.reunitenet.persistence.DatasetEntity;
import com.reunitenet.persistence.DatasetRepository;
import com.reunitenet.persistence.DeletionRequestEntity;
import com.reunitenet.persistence.DeletionRequestRepository;
import com.reunitenet.persistence.SurvivorRecordRepository;
import com.reunitenet.persistence.UserAccountRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Removing a facility file imported by mistake: a coordinator asks, an administrator deletes it or keeps it. */
@Service
@Transactional
public class DatasetDeletionService {
    private final DatasetRepository datasets;
    private final DeletionRequestRepository requests;
    private final SurvivorRecordRepository survivors;
    private final UserAccountRepository users;
    private final CaseStore store;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public DatasetDeletionService(DatasetRepository datasets, DeletionRequestRepository requests,
                                  SurvivorRecordRepository survivors, UserAccountRepository users, CaseStore store,
                                  Clock clock, ApplicationEventPublisher events) {
        this.datasets = datasets;
        this.requests = requests;
        this.survivors = survivors;
        this.users = users;
        this.store = store;
        this.clock = clock;
        this.events = events;
    }

    @PreAuthorize("hasAuthority('REQUEST_DATASET_DELETION')")
    public void request(String datasetId, String reason, String requestedBy) {
        DatasetEntity dataset = locked(datasetId);
        if (requests.existsById(datasetId))
            throw new DatasetConflictException("The deletion of " + dataset.getFileName() + " has already been requested.");
        requests.save(new DeletionRequestEntity(datasetId, requestedBy, users.findById(requestedBy).orElseThrow().getRole(),
                reason == null || reason.isBlank() ? null : reason.trim(), clock.instant()));
        record("Request deletion of " + describe(dataset));
    }

    /** Declines the request: the dataset stays. */
    @PreAuthorize("hasAuthority('DELETE_DATASET')")
    public void keep(String datasetId) {
        DatasetEntity dataset = locked(datasetId);
        if (!requests.existsById(datasetId))
            throw new DatasetConflictException("Nobody has asked to delete " + dataset.getFileName() + ".");
        requests.deleteById(datasetId);
        record("Decline deletion of " + describe(dataset));
    }

    /** What delete() would do right now, without doing it. */
    @PreAuthorize("hasAuthority('DELETE_DATASET')")
    @Transactional(readOnly = true)
    public DeletionImpact preview(String datasetId) {
        return plan(datasets.findById(datasetId).orElseThrow(() -> new DatasetNotFoundException(datasetId))).impact();
    }

    /** One transaction: the people, the cases that listed them, the request and the audit entry change together. */
    @PreAuthorize("hasAuthority('DELETE_DATASET')")
    public DeletionImpact delete(String datasetId) {
        store.holdChanges();                                 // first, so the plan below stays true until we commit
        DatasetEntity dataset = locked(datasetId);
        Plan plan = plan(dataset);
        DeletionImpact impact = plan.impact();
        if (!impact.blockingCases().isEmpty())
            throw new DatasetConflictException(dataset.getFileName() + " cannot be deleted: the confirmed match of "
                    + String.join(", ", impact.blockingCases()) + " is in it.");
        plan.changed().forEach(store::save);
        datasets.flush();                                    // the candidates go first, then Postgres cascades to the people
        datasets.delete(dataset);
        record("Delete " + describe(dataset) + ": " + impact.people() + " people, " + impact.changedCases().size() + " case(s) changed");
        return impact;
    }

    private record Plan(List<ReunificationCase> changed, DeletionImpact impact) { }

    /**
     * Withdraws the people from every case that lists them, in memory only. Each case's State decides whether that is
     * allowed and what follows, so the preview and the deletion can never disagree about the rules.
     */
    private Plan plan(DatasetEntity dataset) {
        Set<String> people = survivors.findIdsByDataset(dataset.getDatasetId());
        List<ReunificationCase> changed = new ArrayList<>();
        List<String> reopened = new ArrayList<>();
        List<String> blocking = new ArrayList<>();
        for (ReunificationCase c : store.findListing(dataset.getDatasetId())) {
            try {
                c.withdrawCandidates(people, dataset.getFileName() + " was deleted");
                changed.add(c);
                if (c.getStatus() == CaseStatus.OPEN) reopened.add(c.getCaseId());
            } catch (InvalidTransitionException e) {
                blocking.add(c.getCaseId());
            }
        }
        return new Plan(changed, new DeletionImpact(people.size(),
                changed.stream().map(ReunificationCase::getCaseId).toList(), reopened, blocking));
    }

    /** Requests and deletions of the same dataset happen one after the other. */
    private DatasetEntity locked(String datasetId) {
        return datasets.findLocked(datasetId).orElseThrow(() -> new DatasetNotFoundException(datasetId));
    }

    private static String describe(DatasetEntity d) { return d.getFileName() + " (" + d.getDatasetId() + ")"; }

    private void record(String description) {
        events.publishEvent(new ActionPerformed(ActionType.IMPORT, null, description));
    }
}
