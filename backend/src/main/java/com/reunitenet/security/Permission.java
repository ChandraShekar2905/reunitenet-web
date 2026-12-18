package com.reunitenet.security;

/** Every protected action in the system (ported from the legacy app; some are used after v1). */
public enum Permission {
    VIEW_DATA, LOAD_SAMPLE_DATA, IMPORT_DATA, FILE_REPORT, SEARCH_MATCHES, REQUEST_REVIEW, CONFIRM_MATCH, REJECT_MATCH,
    MARK_REUNITED, REQUEST_DATASET_DELETION, DELETE_DATASET, RESET_DATA, MANAGE_USERS,
    UNDO_ACTIONS, VIEW_AUDIT, EXPORT_REPORTS
}
