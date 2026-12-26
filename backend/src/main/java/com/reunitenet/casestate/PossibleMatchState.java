package com.reunitenet.casestate;

import com.reunitenet.model.MatchResult;

import java.util.Set;

/** Candidates have been found and are waiting for a volunteer's visual review. */
final class PossibleMatchState implements CaseStateAPI {
    static final PossibleMatchState INSTANCE = new PossibleMatchState();

    private PossibleMatchState() { }

    @Override public void onMatchFound(ReunificationCase c) { /* stay: candidates refreshed */ }
    @Override public void confirmMatch(ReunificationCase c, String recordId) {
        MatchResult m = c.listedCandidate(recordId, "Only one of the listed candidates can be confirmed.");
        c.setConfirmedMatch(m);
        c.clearReviewRequest();
        c.setState(ConfirmedState.INSTANCE);
    }
    @Override public void rejectMatch(ReunificationCase c) {
        c.clearCandidates();
        c.clearReviewRequest();
        c.setState(OpenState.INSTANCE);
    }
    @Override public void markReunited(ReunificationCase c) {
        throw new InvalidTransitionException("Confirm the match before marking reunited.");
    }
    @Override public void requestReview(ReunificationCase c, String recordId, String by) {
        MatchResult m = c.listedCandidate(recordId, "Only one of the listed candidates can be sent for review.");
        c.setReviewRequest(m, by);                  // stays Possible Match until a coordinator decides
    }
    @Override public void withdrawCandidates(ReunificationCase c, Set<String> recordIds, String reason) {
        c.removeCandidates(recordIds, reason);
        if (c.getCandidates().isEmpty()) c.setState(OpenState.INSTANCE);
    }
    @Override public boolean isActive()     { return true; }
    @Override public CaseStatus getStatus() { return CaseStatus.POSSIBLE_MATCH; }
}
