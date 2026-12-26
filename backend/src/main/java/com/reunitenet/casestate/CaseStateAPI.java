package com.reunitenet.casestate;

import java.util.Set;

/**
 * State pattern: each case status decides which actions are allowed and what comes next.
 * The context (ReunificationCase) only talks to this API; the concrete states are hidden in this package.
 */
public interface CaseStateAPI {
    void onMatchFound(ReunificationCase c);
    void confirmMatch(ReunificationCase c, String recordId);
    void rejectMatch(ReunificationCase c);
    void markReunited(ReunificationCase c);
    void requestReview(ReunificationCase c, String recordId, String requestedBy);

    /** These people are leaving the registry, so they can no longer be candidates. The reason goes into the history. */
    void withdrawCandidates(ReunificationCase c, Set<String> recordIds, String reason);

    /** Open and possible-match cases are still being worked on. */
    boolean isActive();

    CaseStatus getStatus();
}
