-- Nobody can open the link before this time. A visitor sees only the day.
ALTER TABLE shared_items
    ADD COLUMN opens_at TIMESTAMPTZ,
    ADD CONSTRAINT shared_items_opens_before_the_end CHECK (opens_at < expires_at),
    ADD CONSTRAINT shared_items_secrets_open_at_once CHECK (opens_at IS NULL OR kind <> 'SECRET');

CREATE INDEX shared_items_opens_at_idx ON shared_items (opens_at) WHERE opens_at IS NOT NULL;
