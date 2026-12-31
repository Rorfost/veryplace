-- A collection holds everything about one topic: notes, files, bookmarks, tasks, short links and texts.
CREATE TABLE collections (
    id          UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id  UUID NOT NULL,
    name        TEXT NOT NULL,
    -- What the collection is about, as plain text. Empty when there is nothing more to say.
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The last change of the name, the description or the things in it.
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Empty when the collection is not in the trash.
    deleted_at  TIMESTAMPTZ,
    CONSTRAINT collections_name_length CHECK (char_length(name) BETWEEN 1 AND 80),
    CONSTRAINT collections_description_length CHECK (char_length(description) BETWEEN 1 AND 1000)
);

-- "Trips" and "trips" would only confuse the user. The trash does not count, so the name of a deleted one is free.
CREATE UNIQUE INDEX collections_name_unique ON collections (account_id, lower(name)) WHERE deleted_at IS NULL;

-- For the trash of one user, and for the job that empties it.
CREATE INDEX collections_trash_of_account_idx ON collections (account_id, deleted_at DESC, id DESC)
    WHERE deleted_at IS NOT NULL;
CREATE INDEX collections_trash_idx ON collections (deleted_at) WHERE deleted_at IS NOT NULL;

-- One place in a collection. The thing itself belongs to another module, and it can be in several collections.
CREATE TABLE collection_things (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    kind          TEXT NOT NULL,
    -- No foreign key, because the thing belongs to another module.
    thing_id      UUID NOT NULL,
    -- The order in the collection. Only the order counts, so there can be holes.
    position      INTEGER NOT NULL,
    added_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT collection_things_kind CHECK (kind IN ('NOTE', 'FILE', 'BOOKMARK', 'TASK', 'LINK', 'TEXT')),
    CONSTRAINT collection_things_unique UNIQUE (collection_id, kind, thing_id)
);

-- For "In which collections is this thing?", and to clean up when a thing is gone.
CREATE INDEX collection_things_thing_idx ON collection_things (thing_id);
