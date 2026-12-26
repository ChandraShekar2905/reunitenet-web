package com.reunitenet.casestate;

import java.util.Set;

/** Final state: the family is together again. Nobody can act on the case any more. */
final class ReunitedState implements CaseStateAPI {
    static final ReunitedState INSTANCE = new ReunitedState();

    private ReunitedState() { }

    private static InvalidTransitionException closed() {
        return new InvalidTransitionException("This case is closed: the family has been reunited.");
    }

    @Override public void onMatchFound(ReunificationCase c)                          { throw closed(); }
    @Override public void confirmMatch(ReunificationCase c, String recordId)         { throw closed(); }
    @Override public void rejectMatch(ReunificationCase c)                           { throw closed(); }
    @Override public void markReunited(ReunificationCase c)                          { throw closed(); }
    @Override public void requestReview(ReunificationCase c, String recordId, String by) { throw closed(); }
    @Override public void withdrawCandidates(ReunificationCase c, Set<String> recordIds, String reason) {
        c.requireConfirmedMatchStays(recordIds);
        c.removeCandidates(recordIds, reason);
    }
    @Override public boolean isActive()     { return false; }
    @Override public CaseStatus getStatus() { return CaseStatus.REUNITED; }
}
