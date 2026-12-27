-- Everything that the admin did: who, what, when and why. The app only adds rows here. It never changes one, and it
-- deletes them only after one year.
CREATE TABLE admin_actions (
    id             UUID PRIMARY KEY,
    -- No foreign keys, because accounts and reports belong to other modules. A row also stays when they are removed.
    admin_id       UUID NOT NULL,
    -- Whom it was about. Empty when somebody without an account shared a reported item.
    account_id     UUID,
    -- The list of kinds is only in the code, because it grows with new features.
    kind           TEXT NOT NULL,
    -- Such as SPAM. Only when the admin stopped something.
    reason         TEXT,
    -- What the admin wrote about it. Users never see it.
    note           TEXT,
    -- The username that the admin took away.
    username       TEXT,
    report_case_id UUID,
    created_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT admin_actions_kind_format CHECK (kind ~ '^[A-Z][A-Z_]*$'),
    CONSTRAINT admin_actions_note_length CHECK (length(note) BETWEEN 1 AND 1000)
);

-- For the history of one user. The IDs follow the order of time.
CREATE INDEX admin_actions_account_id_idx ON admin_actions (account_id, id);

-- For the job that deletes old rows.
CREATE INDEX admin_actions_created_at_idx ON admin_actions (created_at);
