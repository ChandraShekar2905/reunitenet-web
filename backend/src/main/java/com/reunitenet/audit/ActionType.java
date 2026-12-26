package com.reunitenet.audit;

/** The kinds of action the audit trail can be filtered by. Stored by name, so renaming one needs a migration. */
public enum ActionType {
    /** Importing a file, and asking for, declining or carrying out its deletion. */
    IMPORT,
    /** Filing a report, for a missing person or a sibling. */
    REPORT,
    SEARCH,
    /** Asking a coordinator to review a match. */
    REVIEW,
    /** Confirming or rejecting a match, or marking a case reunited. */
    DECISION,
    EXPORT,
    /** Adding an account or changing one. */
    USER
}
