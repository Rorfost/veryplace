-- The rules of everything that a user shares, such as a link, a text or a file. The content is in other tables. Every kind
-- uses this one table, so the same rules work for all of them.
CREATE TABLE shared_items (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. This is not a foreign key, because the accounts table belongs to another module.
    account_id    UUID NOT NULL,
    -- Empty when the item has no end date.
    expires_at    TIMESTAMPTZ,
    -- Empty when the item has no password.
    password_hash TEXT,
    -- Empty when people can open the item as often as they like.
    max_opens     INTEGER,
    open_count    BIGINT NOT NULL DEFAULT 0,
    -- The owner stopped the item. It works again when this is empty.
    turned_off_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT shared_items_expires_later CHECK (expires_at > created_at),
    CONSTRAINT shared_items_max_opens_positive CHECK (max_opens > 0),
    CONSTRAINT shared_items_open_count_not_negative CHECK (open_count >= 0)
);
