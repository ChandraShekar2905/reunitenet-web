package com.reunitenet.casestate;

/** A newly filed case that has no candidate matches yet. States hold no data, so one instance is shared. */
final class OpenState implements CaseStateAPI {
    static final OpenState INSTANCE = new OpenState();

    private OpenState() { }

    @Override public void onMatchFound(ReunificationCase c) { c.setState(PossibleMatchState.INSTANCE); }
    @Override public void confirmMatch(ReunificationCase c, String recordId) {
        throw new IllegalStateException("No match has been found yet.");
    }
    @Override public void rejectMatch(ReunificationCase c) {
        throw new IllegalStateException("There is no match to reject.");
    }
    @Override public void markReunited(ReunificationCase c) {
        throw new IllegalStateException("A match must be confirmed first.");
    }
    @Override public void requestReview(ReunificationCase c, String recordId, String by) {
        throw new IllegalStateException("Search for matches before requesting a review.");
    }
    @Override public boolean isActive()     { return true; }
    @Override public CaseStatus getStatus() { return CaseStatus.OPEN; }
}
