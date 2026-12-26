package com.reunitenet.casestate;

import java.util.Set;

/** A match was confirmed; the family has been notified and a reunion is arranged. */
final class ConfirmedState implements CaseStateAPI {
    static final ConfirmedState INSTANCE = new ConfirmedState();

    private ConfirmedState() { }

    @Override public void onMatchFound(ReunificationCase c) {
        throw new InvalidTransitionException("This case is already confirmed; no new search is needed.");
    }
    @Override public void confirmMatch(ReunificationCase c, String recordId) {
        throw new InvalidTransitionException("A match has already been confirmed for this case.");
    }
    @Override public void rejectMatch(ReunificationCase c) {
        throw new InvalidTransitionException("A confirmed match cannot be rejected.");
    }
    @Override public void markReunited(ReunificationCase c) { c.setState(ReunitedState.INSTANCE); }
    @Override public void requestReview(ReunificationCase c, String recordId, String by) {
        throw new InvalidTransitionException("This case is already confirmed.");
    }
    @Override public void withdrawCandidates(ReunificationCase c, Set<String> recordIds, String reason) {
        c.requireConfirmedMatchStays(recordIds);
        c.removeCandidates(recordIds, reason);
    }
    @Override public boolean isActive()     { return false; }
    @Override public CaseStatus getStatus() { return CaseStatus.CONFIRMED; }
}
