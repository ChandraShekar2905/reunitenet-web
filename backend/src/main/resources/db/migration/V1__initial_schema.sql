-- ReuniteNet V1 schema.
-- Ported from the legacy SQLite tables (README section 8a, SqliteProjectionStore,
-- SqliteUserRepository). Differences from the legacy schema:
--   * The database is now the source of truth, not a projection rebuilt from a
--     command journal, so the `journal` table is left out (undo/redo and the
--     audit trail are post-v1 and will get their own migration).
--   * Live survivor counts on region/facility and copied names (facility_name,
--     survivor_name) are dropped: they are derived with joins / COUNT instead.
--   * Timestamps are TIMESTAMPTZ, dates are DATE, booleans are BOOLEAN, and the
--     per-strategy score breakdown and case history are JSONB.
--   * Passwords are BCrypt hashes (Spring Security), which embed their own salt,
--     so the separate `salt` column is gone.
-- Natural text keys from the sample data (TX-GULF, HOU-BCC, HURR-DELTA, ...) are kept.

-- ---------------------------------------------------------------- users

CREATE TABLE user_account (
    username        TEXT        PRIMARY KEY,
    full_name       TEXT        NOT NULL,
    email           TEXT,
    role            TEXT        NOT NULL CHECK (role IN ('ADMIN', 'COORDINATOR', 'VOLUNTEER')),
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    password_hash   TEXT        NOT NULL,
    failed_attempts INTEGER     NOT NULL DEFAULT 0,
    last_login      TIMESTAMPTZ
);

-- ---------------------------------------------------------------- places and incidents

CREATE TABLE region (
    region_id   TEXT             PRIMARY KEY,
    name        TEXT             NOT NULL,
    state       TEXT,
    latitude    DOUBLE PRECISION,
    longitude   DOUBLE PRECISION
);

CREATE TABLE facility (
    facility_id TEXT             PRIMARY KEY,
    region_id   TEXT             NOT NULL REFERENCES region (region_id),
    name        TEXT             NOT NULL,
    type        TEXT,            -- SHELTER, HOSPITAL, RELIEF_CAMP, ...
    city        TEXT,
    state       TEXT,
    latitude    DOUBLE PRECISION,
    longitude   DOUBLE PRECISION,
    capacity    INTEGER
);

CREATE TABLE incident (
    incident_id TEXT PRIMARY KEY,
    name        TEXT NOT NULL,
    type        TEXT CHECK (type IN ('NATURAL', 'HUMAN_CAUSED')),
    category    TEXT,            -- Hurricane, Flood, Industrial accident, ...
    date        DATE
);

-- ---------------------------------------------------------------- imported data

CREATE TABLE dataset (
    dataset_id  TEXT        PRIMARY KEY,
    file_name   TEXT        NOT NULL,
    format      TEXT        CHECK (format IN ('CSV', 'XML', 'LEGACY_TXT')),
    source_name TEXT,
    facility_id TEXT        REFERENCES facility (facility_id),
    records     INTEGER     NOT NULL DEFAULT 0,
    imported_by TEXT        REFERENCES user_account (username),
    imported_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE deletion_request (
    dataset_id     TEXT        PRIMARY KEY REFERENCES dataset (dataset_id) ON DELETE CASCADE,
    requested_by   TEXT        REFERENCES user_account (username),
    requester_role TEXT,
    reason         TEXT,
    requested_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE survivor_record (
    record_id   TEXT        PRIMARY KEY,
    dataset_id  TEXT        REFERENCES dataset (dataset_id) ON DELETE CASCADE,
    facility_id TEXT        NOT NULL REFERENCES facility (facility_id),
    incident_id TEXT        REFERENCES incident (incident_id),
    full_name   TEXT        NOT NULL,
    age         INTEGER     CHECK (age >= 0),
    gender      TEXT,
    found_at    TEXT,        -- free text from the source file ("north entrance", ...)
    description TEXT,
    photo_path  TEXT,
    registered  TIMESTAMPTZ
);

CREATE INDEX idx_survivor_facility ON survivor_record (facility_id);
CREATE INDEX idx_survivor_incident ON survivor_record (incident_id);

-- ---------------------------------------------------------------- reports and cases

CREATE TABLE missing_person_report (
    report_id           TEXT        PRIMARY KEY,
    full_name           TEXT        NOT NULL,
    age                 INTEGER     CHECK (age >= 0),
    gender              TEXT,
    last_known_location TEXT,
    description         TEXT,
    photo_path          TEXT,
    last_seen_region    TEXT        REFERENCES region (region_id),
    incident_id         TEXT        REFERENCES incident (incident_id),
    reporter_name       TEXT,
    reporter_phone      TEXT,
    reporter_email      TEXT,
    relationship        TEXT,
    sibling_of_case     TEXT,       -- sibling reports are post-v1; kept so the schema matches the ER diagram
    date_reported       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE reunification_case (
    case_id             TEXT        PRIMARY KEY,
    report_id           TEXT        NOT NULL UNIQUE REFERENCES missing_person_report (report_id),
    status              TEXT        NOT NULL CHECK (status IN ('OPEN', 'POSSIBLE_MATCH', 'CONFIRMED', 'REUNITED')),
    priority            INTEGER     NOT NULL,
    confirmed_record_id TEXT        REFERENCES survivor_record (record_id),
    confirmed_score     DOUBLE PRECISION,
    history             JSONB       NOT NULL DEFAULT '[]'::jsonb
);

CREATE INDEX idx_case_status ON reunification_case (status);

CREATE TABLE match_result (
    case_id     TEXT             NOT NULL REFERENCES reunification_case (case_id) ON DELETE CASCADE,
    record_id   TEXT             NOT NULL REFERENCES survivor_record (record_id) ON DELETE CASCADE,
    total_score DOUBLE PRECISION NOT NULL CHECK (total_score BETWEEN 0 AND 1),
    breakdown   JSONB,           -- {"Phonetic Name": 0.95, "Age Range": 1.0, ...}
    confirmed   BOOLEAN          NOT NULL DEFAULT FALSE,
    PRIMARY KEY (case_id, record_id)
);

CREATE TABLE review_request (
    case_id      TEXT             PRIMARY KEY REFERENCES reunification_case (case_id) ON DELETE CASCADE,
    record_id    TEXT             REFERENCES survivor_record (record_id),
    score        DOUBLE PRECISION,
    requested_by TEXT             REFERENCES user_account (username),
    requested_at TIMESTAMPTZ      NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------- notifications

CREATE TABLE notification (
    notification_id BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    logged_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    channel         TEXT        NOT NULL CHECK (channel IN ('SMS', 'EMAIL', 'ALERT', 'SYSTEM')),
    recipient       TEXT,
    case_id         TEXT        REFERENCES reunification_case (case_id) ON DELETE SET NULL,
    delivered_via   TEXT,
    message         TEXT        NOT NULL
);

CREATE INDEX idx_notification_case ON notification (case_id);
