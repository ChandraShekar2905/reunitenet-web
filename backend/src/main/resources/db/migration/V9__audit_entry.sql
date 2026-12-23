-- Who did what and when. Rows are only ever added.
-- Username and case id are plain text, not foreign keys: the record must outlive the account and the case.
CREATE TABLE audit_entry (
    audit_id    BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    at          TIMESTAMPTZ NOT NULL,
    username    TEXT        NOT NULL,
    role        TEXT,
    case_id     TEXT,
    description TEXT        NOT NULL
);
