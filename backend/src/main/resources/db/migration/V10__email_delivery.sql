-- E-mails to families use the notification table as an outbox: a row is saved together with the case change,
-- then sent in the background. The new columns are NULL for the other channels.
ALTER TABLE notification
    ADD COLUMN subject TEXT,
    ADD COLUMN status  TEXT CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    ADD COLUMN sent_at TIMESTAMPTZ,
    ADD COLUMN error   TEXT,
    ADD CONSTRAINT email_has_status CHECK (channel <> 'EMAIL' OR (status IS NOT NULL AND recipient IS NOT NULL));
