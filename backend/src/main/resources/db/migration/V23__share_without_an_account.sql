-- People can share without an account. Then an item has no owner, and it always has an end.
ALTER TABLE shared_items
    ALTER COLUMN account_id DROP NOT NULL,
    -- The end of the link that a guest chose, such as "my-trip" in /s/my-trip. It stays when the item moves into an
    -- account, so the link keeps working. The column "name" is only for links such as /s/raj/my-trip.
    ADD COLUMN guest_name TEXT,
    -- Only the browser of the guest knows the key. Empty when the item belongs to an account.
    ADD COLUMN guest_key_hash BYTEA,
    ADD CONSTRAINT shared_items_guest_name_unique UNIQUE (guest_name),
    ADD CONSTRAINT shared_items_guest_name_format CHECK (guest_name ~ '^[a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?$'),
    -- A code and a name of a guest have the same address, so a name must never look like a code.
    ADD CONSTRAINT shared_items_guest_name_is_no_code CHECK (guest_name !~ '^[2-9bcdfghjkmnpqrstvwxyz]{8,}$'),
    ADD CONSTRAINT shared_items_owner_or_guest CHECK ((account_id IS NULL) = (guest_key_hash IS NOT NULL)),
    -- Everything else needs an account.
    ADD CONSTRAINT shared_items_guest_has_only_basics CHECK (
        account_id IS NOT NULL
        OR (expires_at IS NOT NULL AND name IS NULL AND password_hash IS NULL AND max_opens IS NULL)
    );

-- For the job that deletes old items of guests.
CREATE INDEX shared_items_guests_end_idx ON shared_items (expires_at) WHERE account_id IS NULL;
