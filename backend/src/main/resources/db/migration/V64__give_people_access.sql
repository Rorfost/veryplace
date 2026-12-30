-- The owner of a thing gives one person a right to it. A thing is a kind and an ID, and it belongs to another module, so
-- there are no foreign keys.
CREATE TABLE access_people (
    id           UUID PRIMARY KEY DEFAULT uuidv7(),
    kind         TEXT NOT NULL,
    item_id      UUID NOT NULL,
    -- Always asked together with the ID, because the browser chooses the ID of a note.
    owner_id     UUID NOT NULL,
    -- Who gets the access.
    account_id   UUID NOT NULL,
    access_right TEXT NOT NULL,
    given_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT access_people_kind CHECK (kind IN ('COLLECTION', 'NOTE', 'FILE')),
    -- ADD waits for its own feature. Nobody can choose it yet.
    CONSTRAINT access_people_right CHECK (access_right IN ('VIEW', 'ADD', 'EDIT')),
    CONSTRAINT access_people_not_the_owner CHECK (account_id <> owner_id),
    CONSTRAINT access_people_unique UNIQUE (account_id, owner_id, kind, item_id)
);

-- For the list of people of one thing, and to clean up when the thing or its owner is gone.
CREATE INDEX access_people_owner_idx ON access_people (owner_id, item_id);
