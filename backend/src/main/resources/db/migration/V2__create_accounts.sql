CREATE TABLE accounts (
    id                UUID PRIMARY KEY DEFAULT uuidv7(),
    email             TEXT NOT NULL,
    name              TEXT NOT NULL,
    -- Empty for people who only log in with Google.
    password_hash     TEXT,
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The user asked to delete the account. They can still restore it for 30 days.
    deleted_at        TIMESTAMPTZ,
    -- Deleted accounts keep their email reserved, so a restore can never clash with a new account.
    CONSTRAINT accounts_email_unique UNIQUE (email),
    -- Lowercase only, so "Raj@x.com" and "raj@x.com" cannot become two accounts.
    CONSTRAINT accounts_email_lowercase CHECK (email = lower(email)),
    -- Only a basic check. The confirmation email shows whether the address is real.
    CONSTRAINT accounts_email_format CHECK (email ~ '^[^\s@]+@[^\s@]+$' AND char_length(email) <= 254),
    CONSTRAINT accounts_name_length CHECK (name ~ '\S' AND char_length(name) <= 100)
);
