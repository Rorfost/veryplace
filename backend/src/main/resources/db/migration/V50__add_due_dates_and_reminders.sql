-- due_on, due_time and reminder_local are what the user chose. They have no time zone: "9:00" stays 9:00 when the user
-- moves to another country.
--
-- remind_at is the real moment. It is empty when there is nothing to send: without a reminder, after we sent it, and
-- when its time was already over.
ALTER TABLE tasks
    ADD COLUMN due_on         DATE,
    ADD COLUMN due_time       TIME,
    ADD COLUMN reminder       TEXT,
    ADD COLUMN reminder_local TIMESTAMP,
    ADD COLUMN remind_at      TIMESTAMPTZ,

    ADD CONSTRAINT tasks_time_needs_date CHECK (due_time IS NULL OR due_on IS NOT NULL),
    ADD CONSTRAINT tasks_reminder CHECK (reminder IN ('AT_DUE_TIME', 'HOUR_BEFORE', 'DAY_BEFORE', 'CUSTOM')),
    ADD CONSTRAINT tasks_reminder_needs_date CHECK (reminder IS NULL OR reminder = 'CUSTOM' OR due_on IS NOT NULL),
    ADD CONSTRAINT tasks_custom_reminder_has_time
        CHECK ((reminder IS NOT DISTINCT FROM 'CUSTOM') = (reminder_local IS NOT NULL)),
    ADD CONSTRAINT tasks_moment_needs_reminder CHECK (remind_at IS NULL OR reminder IS NOT NULL);

-- For the job that sends the reminders.
CREATE INDEX tasks_reminders_idx ON tasks (remind_at)
    WHERE remind_at IS NOT NULL AND done_at IS NULL AND deleted_at IS NULL;
