-- What happened with the login and the security of an account, such as a new password. Only its owner may see it. Never
-- save a password, a code, an email address or a network (IP) address here.
CREATE TABLE security_events (
    id         UUID PRIMARY KEY,
    account_id UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    -- The list of kinds is only in the code, because it grows with new features.
    kind       TEXT NOT NULL,
    -- Such as "Chrome" and "Windows". Empty when we do not know them.
    browser    TEXT,
    system     TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT security_events_kind_format CHECK (kind ~ '^[A-Z][A-Z_]*$')
);

-- For the list that a user sees. The IDs follow the order of time.
CREATE INDEX security_events_account_id_idx ON security_events (account_id, id);

-- For the job that deletes old rows.
CREATE INDEX security_events_created_at_idx ON security_events (created_at);
