-- The tags of a user. One list for the whole account, so a tag means the same everywhere.
-- The tables of other modules save which item has which tag.
CREATE TABLE tags (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    name       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT tags_name_length CHECK (char_length(name) BETWEEN 1 AND 40)
);

-- "Work" and "work" would only confuse the user.
CREATE UNIQUE INDEX tags_name_unique ON tags (account_id, lower(name));
