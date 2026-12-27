-- When each background job ran the last time. The admin sees it, so a broken job does not stay hidden in the logs.
CREATE TABLE job_runs (
    -- The name of the job, such as delete-old-files.
    job        TEXT PRIMARY KEY,
    started_at TIMESTAMPTZ NOT NULL,
    -- Older than started_at while the job works. Empty during its first run.
    ended_at   TIMESTAMPTZ,
    -- About the last run that ended.
    failed     BOOLEAN NOT NULL DEFAULT FALSE,
    -- The last time without an error. Empty when it never worked.
    worked_at  TIMESTAMPTZ
);

-- Empty while a job still works on the thing. So we can tell this from a thing that failed and waits for its next try.
ALTER TABLE job_tries ADD COLUMN failed_at TIMESTAMPTZ;

-- Emails and other events that never worked and will not be tried again. Only what it was and when, never for whom.
CREATE TABLE given_up_events (
    id          UUID PRIMARY KEY,
    -- The name of the event, such as PasswordResetRequested.
    kind        TEXT NOT NULL,
    given_up_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
