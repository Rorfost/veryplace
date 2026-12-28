-- The public name of each user, and the name that the user had before. Both are in one table, so nobody can take a name
-- that someone else uses or still has reserved.
CREATE TABLE usernames (
    username       TEXT PRIMARY KEY,
    account_id     UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    -- Empty for the current name. An old name is free for everyone after this time.
    reserved_until TIMESTAMPTZ,
    CONSTRAINT usernames_username_format CHECK (username ~ '^[a-z][a-z0-9_]{2,29}$')
);

-- Each account has at most one current name and one old name.
CREATE UNIQUE INDEX usernames_one_current_one_old_idx ON usernames (account_id, (reserved_until IS NULL));

-- For the job that deletes old names.
CREATE INDEX usernames_reserved_until_idx ON usernames (reserved_until) WHERE reserved_until IS NOT NULL;
