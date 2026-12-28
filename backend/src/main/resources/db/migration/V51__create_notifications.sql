-- What we told a user. It never has the words of the message, because they come from private things such as a task.
CREATE TABLE notifications (
    id         UUID        PRIMARY KEY DEFAULT uuidv7(),
    account_id UUID        NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    kind       TEXT        NOT NULL CONSTRAINT notifications_kind CHECK (kind IN ('TASK_REMINDER')),
    -- The thing that it is about, such as a task. No foreign key, because the thing belongs to another module.
    source_id  UUID        NOT NULL,
    -- The moment that the user chose for it. The same thing can have a new moment later.
    due_at     TIMESTAMPTZ NOT NULL,
    sent_at    TIMESTAMPTZ NOT NULL,

    -- So nobody gets the same message two times.
    CONSTRAINT notifications_only_once UNIQUE (kind, source_id, due_at)
);

-- For the messages of one user, and when the account is deleted.
CREATE INDEX notifications_account_idx ON notifications (account_id, sent_at);

-- For the limit of each day, and for deleting old ones.
CREATE INDEX notifications_sent_idx ON notifications (sent_at);
