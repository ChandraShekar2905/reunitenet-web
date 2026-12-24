-- What kind of action an audit entry records, so the trail can be filtered without searching its text.
-- Nullable on purpose: during a deploy the previous version still writes entries without it for a moment.
ALTER TABLE audit_entry ADD COLUMN action_type TEXT
    CHECK (action_type IN ('IMPORT', 'REPORT', 'SEARCH', 'REVIEW', 'DECISION', 'EXPORT'));

-- Entries written before this column: every description starts with (or contains) fixed words set by the code.
UPDATE audit_entry SET action_type = CASE
    WHEN description LIKE 'Import %'                                            THEN 'IMPORT'
    WHEN description LIKE 'File report %' OR description LIKE 'File sibling %'  THEN 'REPORT'
    WHEN description LIKE 'Request review %'                                    THEN 'REVIEW'
    WHEN description LIKE 'Confirm match %' OR description LIKE 'Reject candidates %'
      OR description LIKE 'Mark % reunited'                                     THEN 'DECISION'
    WHEN description LIKE 'Export %'                                            THEN 'EXPORT'
    WHEN description LIKE '%search for CASE-%'                                  THEN 'SEARCH'
END;
