-- A new email that waits until the user opens the link in its inbox. A newer change replaces it.
CREATE TABLE email_changes (
    account_id UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    new_email  TEXT NOT NULL,
    -- SHA-256 of the code in the link. The code itself is only in the email.
    token_hash BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    -- The same rules as in "accounts". Two users may want the same email, and the first one who confirms it gets it.
    CONSTRAINT email_changes_new_email_lowercase CHECK (new_email = lower(new_email)),
    CONSTRAINT email_changes_new_email_format CHECK (new_email ~ '^[^\s@]+@[^\s@]+$' AND char_length(new_email) <= 254),
    CONSTRAINT email_changes_token_hash_unique UNIQUE (token_hash),
    CONSTRAINT email_changes_token_hash_length CHECK (octet_length(token_hash) = 32),
    CONSTRAINT email_changes_expires_later CHECK (expires_at > created_at)
);

-- What the account had before the last email change. With the link in the old inbox, the owner can bring it back. While
-- this row is valid, the email cannot change again.
CREATE TABLE email_undos (
    account_id    UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    old_email     TEXT NOT NULL,
    -- Someone who took the account could also connect their own Google login.
    old_google_id TEXT,
    token_hash    BYTEA NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    expires_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT email_undos_old_email_lowercase CHECK (old_email = lower(old_email)),
    CONSTRAINT email_undos_old_email_format CHECK (old_email ~ '^[^\s@]+@[^\s@]+$' AND char_length(old_email) <= 254),
    CONSTRAINT email_undos_token_hash_unique UNIQUE (token_hash),
    CONSTRAINT email_undos_token_hash_length CHECK (octet_length(token_hash) = 32),
    CONSTRAINT email_undos_expires_later CHECK (expires_at > created_at)
);
