-- What a job works on now, and what failed and waits for its next try. A job deletes the row when the work is done.
CREATE TABLE job_tries (
    -- The name of the job, such as delete-old-files.
    job         TEXT NOT NULL,
    item_id     UUID NOT NULL,
    tries       INTEGER NOT NULL DEFAULT 1,
    -- Nobody else may work on the item before this time.
    next_try_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (job, item_id),
    CONSTRAINT job_tries_tries_positive CHECK (tries > 0)
);
