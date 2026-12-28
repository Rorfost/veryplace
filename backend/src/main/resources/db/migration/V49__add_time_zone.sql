-- The name of a time zone, such as "Asia/Kolkata". Empty until we know it.
ALTER TABLE account_settings
    ADD COLUMN time_zone TEXT,
    ADD CONSTRAINT account_settings_time_zone CHECK (char_length(time_zone) BETWEEN 1 AND 100);
