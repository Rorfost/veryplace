-- The link to restore a deleted account. A newer link replaces it. It goes away when the account is restored or removed.
CREATE TABLE account_restores (
    account_id UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    -- SHA-256 of the code in the link. The code itself is only in the email.
    token_hash BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT account_restores_token_hash_unique UNIQUE (token_hash),
    CONSTRAINT account_restores_token_hash_length CHECK (octet_length(token_hash) = 32),
    CONSTRAINT account_restores_expires_later CHECK (expires_at > created_at)
);
