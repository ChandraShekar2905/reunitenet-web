package com.reunitenet.casestate;

import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * State pattern - Context. Tracks one search from the family's report to reunion.
 * Every lifecycle action is delegated to the current state, through CaseStateAPI only.
 */
public class ReunificationCase {
    private final String caseId;
    private final MissingPersonReport report;
    private final Clock clock;
    private CaseStateAPI state = OpenState.INSTANCE;
    private List<MatchResult> candidates = new ArrayList<>();
    private MatchResult confirmedMatch;
    private ReviewRequest reviewRequest;
    private final List<CaseEvent> history = new ArrayList<>();

    public ReunificationCase(String caseId, MissingPersonReport report) {
        this(caseId, report, Clock.systemUTC());
    }

    /** The clock decides history and review timestamps; tests pass a fixed one. */
    public ReunificationCase(String caseId, MissingPersonReport report, Clock clock) {
        this.caseId = caseId;
        this.report = report;
        this.clock = clock;
        log("Case created from report " + report.reportId() + " (status: Open)");
    }

    private ReunificationCase(String caseId, MissingPersonReport report, Clock clock, CaseStatus status) {
        this.caseId = caseId;
        this.report = report;
        this.clock = clock;
        this.state = stateFor(status);
    }

    /**
     * Rebuilds a saved case exactly as it was (used when loading from the database); writes no history.
     * confirmedRecordId must name one of the candidates, or be null.
     */
    public static ReunificationCase restore(String caseId, MissingPersonReport report, CaseStatus status,
                                            List<MatchResult> candidates, String confirmedRecordId,
                                            ReviewRequest reviewRequest, List<CaseEvent> history, Clock clock) {
        ReunificationCase c = new ReunificationCase(caseId, report, clock, status);
        c.candidates = new ArrayList<>(candidates);
        c.confirmedMatch = confirmedRecordId == null ? null
                : c.listedCandidate(confirmedRecordId, "Confirmed record " + confirmedRecordId + " is not a candidate");
        c.reviewRequest = reviewRequest;
        c.history.addAll(history);
        return c;
    }

    /** The one shared instance for each status: states hold no data. */
    private static CaseStateAPI stateFor(CaseStatus status) {
        return switch (status) {
            case OPEN -> OpenState.INSTANCE;
            case POSSIBLE_MATCH -> PossibleMatchState.INSTANCE;
            case CONFIRMED -> ConfirmedState.INSTANCE;
            case REUNITED -> ReunitedState.INSTANCE;
        };
    }

    // ---------------------------------------------------------------- lifecycle (delegated to the state)

    public void onMatchFound(List<MatchResult> results) {
        if (results.isEmpty()) {
            log("Search returned no matches");
            return;
        }
        state.onMatchFound(this);                    // validates and transitions
        this.candidates = new ArrayList<>(results);
        log("Search returned " + results.size() + " candidate(s); best " + results.get(0).scorePercent() + "%");
    }

    /**
     * Adds newly registered people to the candidates, best first. Unlike a search, this keeps the current
     * candidates, so a match waiting for review is never dropped. The reason goes into the history.
     */
    public void addCandidates(List<MatchResult> fresh, String reason) {
        if (fresh.isEmpty()) return;
        state.onMatchFound(this);                    // validates and transitions
        candidates.addAll(fresh);
        candidates.sort(Comparator.comparingDouble(MatchResult::totalScore).reversed());
        log(reason);
    }

    public void confirmMatch(String recordId)                       { state.confirmMatch(this, recordId); }
    public void rejectMatch()                                       { state.rejectMatch(this); }
    public void markReunited()                                      { state.markReunited(this); }
    public void requestReview(String recordId, String requestedBy)  { state.requestReview(this, recordId, requestedBy); }

    /**
     * Drops people who are leaving the registry from the candidates. Refused, with nothing changed, if one of them is
     * the confirmed match. Returns whether this case listed any of them, so whether it needs saving.
     */
    public boolean withdrawCandidates(Set<String> recordIds, String reason) {
        if (candidates.stream().noneMatch(m -> recordIds.contains(m.recordId()))) return false;
        state.withdrawCandidates(this, recordIds, reason);      // validates and transitions
        return true;
    }

    /** Records in both histories that the sibling's report was cloned from this case. Any status allows it. */
    public void linkSibling(ReunificationCase sibling) {
        sibling.log("Sibling of " + caseId + " (" + report.profile().getFullName() + "): report copied from it");
        log("Sibling report filed: " + sibling.caseId + " (" + sibling.report.profile().getFullName() + ")");
    }

    // ---------------------------------------------------------------- used by the states only

    void setState(CaseStateAPI next) {
        log(state.getStatus().getLabel() + " -> " + next.getStatus().getLabel());
        this.state = next;
    }

    /** A candidate from the current list, or the given error: states never act on a match that was not offered. */
    MatchResult listedCandidate(String recordId, String error) {
        return candidates.stream().filter(m -> m.recordId().equals(recordId)).findFirst()
                .orElseThrow(() -> new InvalidTransitionException(error));
    }

    void setConfirmedMatch(MatchResult m) {
        this.confirmedMatch = m;
        log("Confirmed match: " + m.survivor().profile().getFullName() + " at " + m.survivor().facilityName());
    }

    void setReviewRequest(MatchResult m, String requestedBy) {
        this.reviewRequest = new ReviewRequest(m.recordId(), m.totalScore(), requestedBy, clock.instant());
        log("Review requested" + (requestedBy == null ? "" : " by " + requestedBy)
                + " for " + m.survivor().profile().getFullName()
                + " (" + m.scorePercent() + "%)");
    }

    void clearReviewRequest() { this.reviewRequest = null; }

    void clearCandidates() {
        this.candidates = new ArrayList<>();
        log("Candidates rejected by volunteer");
    }

    /** Also drops a review request for one of these people: there is nobody left to review. */
    void removeCandidates(Set<String> recordIds, String reason) {
        int before = candidates.size();
        candidates.removeIf(m -> recordIds.contains(m.recordId()));
        log(reason + ": " + (before - candidates.size()) + " candidate(s) removed");
        if (reviewRequest != null && recordIds.contains(reviewRequest.recordId())) {
            clearReviewRequest();
            log("Review request withdrawn: the person is no longer listed");
        }
    }

    void requireConfirmedMatchStays(Set<String> recordIds) {
        if (recordIds.contains(confirmedMatch.recordId()))
            throw new InvalidTransitionException(caseId + " is " + getStatus().getLabel().toLowerCase(Locale.ROOT) + " with "
                    + confirmedMatch.survivor().profile().getFullName() + ", so this person cannot be removed.");
    }

    private void log(String text) { history.add(new CaseEvent(clock.instant(), text)); }

    // ---------------------------------------------------------------- queries

    public String getCaseId()                { return caseId; }
    public MissingPersonReport getReport()   { return report; }
    public CaseStatus getStatus()            { return state.getStatus(); }
    public boolean isActive()                { return state.isActive(); }
    public List<MatchResult> getCandidates() { return Collections.unmodifiableList(candidates); }
    public MatchResult getConfirmedMatch()   { return confirmedMatch; }
    public ReviewRequest getReviewRequest()  { return reviewRequest; }
    public boolean isAwaitingReview()        { return reviewRequest != null; }
    public List<CaseEvent> getHistory()      { return Collections.unmodifiableList(history); }
}
