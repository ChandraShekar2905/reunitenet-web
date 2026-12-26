package com.reunitenet.persistence;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.casestate.ReviewRequest;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.SurvivorRecord;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Saves and loads ReunificationCase objects (report, case row, candidates, review request). */
@Repository                       // a @Component that also turns JPA exceptions into Spring's (DataAccessException)
@Transactional
public class CaseStore {
    /** CASE-2 before CASE-10. */
    private static final Comparator<ReunificationCase> BY_NUMBER =
            Comparator.comparingLong(c -> Long.parseLong(c.getCaseId().replaceAll("\\D", "")));

    private final ReunificationCaseRepository cases;
    private final ReviewRequestRepository reviews;
    private final SurvivorRecordRepository survivors;
    private final Clock clock;
    private final EntityManager em;

    public CaseStore(ReunificationCaseRepository cases, ReviewRequestRepository reviews,
                     SurvivorRecordRepository survivors, Clock clock, EntityManager em) {
        this.em = em;
        this.cases = cases;
        this.reviews = reviews;
        this.survivors = survivors;
        this.clock = clock;
    }

    /** "CASE-7" and "RPT-7" share one number. */
    public long nextNumber() { return cases.nextIdNumber(); }

    /**
     * Saves a new case together with its report.
     * persist(), not the repository's save(): our ids are assigned (CASE-7), so save() would assume the row
     * already exists and merge() a copy instead of making this new entity managed.
     */
    public void create(ReunificationCase c) {
        em.persist(new ReunificationCaseEntity(c, MissingPersonReportEntity.from(c.getReport())));
    }

    /**
     * Writes the case's current state over the saved one, or throws OptimisticLockingFailureException if someone
     * else saved it since it was loaded. The version is checked first, before any candidate row is written:
     * otherwise two searches adding the same candidates would fail on a duplicate key instead.
     * The same goes for a candidate whose dataset was deleted since. After the version check no deletion can
     * start before we commit (see holdChanges), so a candidate that exists now still exists then.
     */
    public void save(ReunificationCase c) {
        ReunificationCaseEntity e = cases.findById(c.getCaseId())
                .orElseThrow(() -> new IllegalArgumentException("Case " + c.getCaseId() + " was never created"));
        em.lock(e, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        requireCandidatesExist(c);
        e.apply(c);                              // a managed entity: changes are written at commit, no save() needed
        ReviewRequest r = c.getReviewRequest();
        if (r != null) reviews.save(ReviewRequestEntity.from(c.getCaseId(), r));
        else reviews.deleteById(c.getCaseId());
    }

    private void requireCandidatesExist(ReunificationCase c) {
        Set<String> wanted = c.getCandidates().stream().map(MatchResult::recordId).collect(Collectors.toSet());
        if (!wanted.isEmpty() && survivors.findExistingIds(wanted).size() < wanted.size())
            throw new OptimisticLockingFailureException("A candidate of " + c.getCaseId() + " has just been deleted");
    }

    /**
     * Waits for case changes in progress to finish and makes new ones wait until this transaction ends; reading goes
     * on as usual. For the rare action that touches many cases at once. A table lock is simpler to get right here
     * than row locks: a search may be about to add the very people being deleted to a case we have not looked at.
     */
    public void holdChanges() {
        em.createNativeQuery("LOCK TABLE reunification_case IN SHARE ROW EXCLUSIVE MODE").executeUpdate();
    }

    /** The cases with a candidate from this dataset, in case order. */
    @Transactional(readOnly = true)
    public List<ReunificationCase> findListing(String datasetId) {
        return cases.findIdsListingDataset(datasetId).stream().map(id -> find(id).orElseThrow()).sorted(BY_NUMBER).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ReunificationCase> find(String caseId) {
        return cases.findById(caseId).map(e -> toDomain(e, reviews.findById(caseId).map(ReviewRequestEntity::toDomain).orElse(null)));
    }

    @Transactional(readOnly = true)
    public List<ReunificationCase> findAll() {
        Map<String, ReviewRequest> reviewByCase = reviews.findAll().stream()
                .collect(Collectors.toMap(ReviewRequestEntity::getCaseId, ReviewRequestEntity::toDomain));
        return cases.findAllWithReportAndCandidates().stream()
                .map(e -> toDomain(e, reviewByCase.get(e.getCaseId())))
                .sorted(BY_NUMBER)
                .toList();
    }

    private ReunificationCase toDomain(ReunificationCaseEntity e, ReviewRequest review) {
        Set<String> ids = e.getCandidates().stream().map(MatchResultEntity::getRecordId).collect(Collectors.toSet());
        Map<String, SurvivorRecord> survivorById = ids.isEmpty() ? Map.of()
                : survivors.findAllWithFacilityByIds(ids).stream().map(SurvivorRecordEntity::toDomain)
                        .collect(Collectors.toMap(SurvivorRecord::recordId, Function.identity()));
        List<MatchResult> candidates = e.getCandidates().stream()
                .map(m -> new MatchResult(survivorById.get(m.getRecordId()), m.getTotalScore(), m.getBreakdown()))
                .sorted(Comparator.comparingDouble(MatchResult::totalScore).reversed())
                .toList();
        return ReunificationCase.restore(e.getCaseId(), e.getReport().toDomain(), e.getStatus(), candidates,
                e.getConfirmedRecordId(), review, e.getHistory(), clock);
    }
}
