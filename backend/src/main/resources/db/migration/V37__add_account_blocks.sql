-- VeryPlace blocked the account, for example because of spam. Nobody can log in to it, and its shared links stop. It is
-- not the same as deleted_at: the account does not go away, and the owner cannot undo it. Both columns are empty when
-- the account is not blocked.
ALTER TABLE accounts
    ADD COLUMN blocked_at TIMESTAMPTZ,
    -- Such as SPAM. The list of reasons is only in the code.
    ADD COLUMN block_reason TEXT,
    ADD CONSTRAINT accounts_block_has_reason CHECK ((blocked_at IS NULL) = (block_reason IS NULL));

-- Usernames that we took away, for example because they insult somebody. Nobody can choose them again. They have no
-- account here, so they stay when the account is removed.
CREATE TABLE banned_usernames (
    username  TEXT PRIMARY KEY,
    banned_at TIMESTAMPTZ NOT NULL
);
