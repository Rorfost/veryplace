-- The totals of the whole app for each day, for the charts of the admin. Nothing here is about one person, so the rows
-- stay for ever. A day starts at midnight UTC.
CREATE TABLE daily_numbers (
    day            DATE PRIMARY KEY,
    new_users      BIGINT NOT NULL,
    new_items      BIGINT NOT NULL,
    opens          BIGINT NOT NULL,
    traffic_bytes  BIGINT NOT NULL,
    -- At the end of the day. Empty when the backend was off then, because nobody can count these two later.
    storage_bytes  BIGINT,
    database_bytes BIGINT
);

-- The background job that the admin started, such as delete-old-files.
ALTER TABLE admin_actions ADD COLUMN job TEXT;
