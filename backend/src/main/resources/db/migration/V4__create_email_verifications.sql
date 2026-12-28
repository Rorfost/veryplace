-- The newest confirmation link of each account. The row is removed when the email is confirmed.
CREATE TABLE email_verifications (
    account_id UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    -- SHA-256 of the code in the link. The code itself is only in the email.
    token_hash BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT email_verifications_token_hash_unique UNIQUE (token_hash),
    CONSTRAINT email_verifications_token_hash_length CHECK (octet_length(token_hash) = 32),
    CONSTRAINT email_verifications_expires_later CHECK (expires_at > created_at)
);
