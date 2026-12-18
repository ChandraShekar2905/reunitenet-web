-- Facility exports only record the day a person was registered, not a time.
ALTER TABLE survivor_record ALTER COLUMN registered TYPE DATE;
