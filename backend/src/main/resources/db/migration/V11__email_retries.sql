-- Retrying e-mails: how often each was tried, and when it may next be tried. An e-mail stays PENDING until it is
-- sent or the last attempt fails.
ALTER TABLE notification
    ADD COLUMN attempts        INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN next_attempt_at TIMESTAMPTZ;

UPDATE notification SET next_attempt_at = logged_at WHERE status = 'PENDING';
UPDATE notification SET attempts = 1 WHERE status IN ('SENT', 'FAILED');

-- Holds only waiting e-mails, so looking for work stays fast however many have been sent.
CREATE INDEX idx_notification_waiting ON notification (next_attempt_at) WHERE status = 'PENDING';
