-- The private tasks of the users.
CREATE TABLE tasks (
    id          UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id  UUID NOT NULL,
    title       TEXT NOT NULL,
    -- More about the task, as plain text. Empty when there is nothing more to say.
    description TEXT,
    -- Empty while the task is open.
    done_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Empty when the task is not in the trash.
    deleted_at  TIMESTAMPTZ,
    CONSTRAINT tasks_title_length CHECK (char_length(title) BETWEEN 1 AND 200),
    CONSTRAINT tasks_description_length CHECK (char_length(description) BETWEEN 1 AND 5000)
);

-- For the list of a user.
CREATE INDEX tasks_account_idx ON tasks (account_id, done_at) WHERE deleted_at IS NULL;

-- For the job that empties the trash.
CREATE INDEX tasks_trash_idx ON tasks (deleted_at) WHERE deleted_at IS NOT NULL;
