-- Every token carries the version its account had at sign-in. Raising the version ends all earlier sessions at once.
ALTER TABLE user_account ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;

-- The audit trail gets a kind of action for changes to accounts.
ALTER TABLE audit_entry DROP CONSTRAINT audit_entry_action_type_check;
ALTER TABLE audit_entry ADD CONSTRAINT audit_entry_action_type_check
    CHECK (action_type IN ('IMPORT', 'REPORT', 'SEARCH', 'REVIEW', 'DECISION', 'EXPORT', 'USER'));
