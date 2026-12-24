-- The ID that Google gives to each of its users. It never changes, but an email can. Empty for people who never logged
-- in with Google.
ALTER TABLE accounts
    ADD COLUMN google_id TEXT,
    ADD CONSTRAINT accounts_google_id_unique UNIQUE (google_id),
    ADD CONSTRAINT accounts_google_id_length CHECK (char_length(google_id) BETWEEN 1 AND 255);
