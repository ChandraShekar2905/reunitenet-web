-- Optimistic locking: every save adds 1 and checks the number it read is still current,
-- so two people changing the same case can't silently overwrite each other.
ALTER TABLE reunification_case ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
