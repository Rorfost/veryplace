-- An old username stays with its owner forever. So an old link, such as /s/raj/my-trip, never opens something of a
-- stranger. Before, an old name was free for everyone after 30 days.
ALTER TABLE usernames RENAME COLUMN reserved_until TO replaced_at;

-- Empty for the current name. For an old name, the moment when the user chose another one.
UPDATE usernames SET replaced_at = replaced_at - INTERVAL '30 days' WHERE replaced_at IS NOT NULL;

DROP INDEX usernames_one_current_one_old_idx;
DROP INDEX usernames_reserved_until_idx;

CREATE UNIQUE INDEX usernames_one_current_idx ON usernames (account_id) WHERE replaced_at IS NULL;

-- For the last change of a user.
CREATE INDEX usernames_replaced_at_idx ON usernames (account_id, replaced_at);
