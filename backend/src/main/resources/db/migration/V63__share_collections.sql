ALTER TABLE collections
    -- Visitors see the name of the owner only when the owner wants it.
    ADD COLUMN shows_owner BOOLEAN NOT NULL DEFAULT FALSE,
    -- Everything in the collection is a step that each person can tick off alone.
    ADD COLUMN has_steps   BOOLEAN NOT NULL DEFAULT FALSE;

-- A heading between the things of a collection, such as "Day 1".
CREATE TABLE collection_sections (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    title         TEXT NOT NULL,
    -- The order in the collection. Only the order counts, so there can be holes.
    position      INTEGER NOT NULL,
    CONSTRAINT collection_sections_title_length CHECK (char_length(title) BETWEEN 1 AND 80)
);

CREATE INDEX collection_sections_collection_idx ON collection_sections (collection_id);

ALTER TABLE collection_things
    -- Only the owner sees it, also when the collection has a link.
    ADD COLUMN is_private BOOLEAN NOT NULL DEFAULT FALSE,
    -- Empty for the things above the first heading.
    ADD COLUMN section_id UUID REFERENCES collection_sections (id) ON DELETE SET NULL;

CREATE INDEX collection_things_section_idx ON collection_things (section_id) WHERE section_id IS NOT NULL;

-- The own progress of one person in a collection with steps. Nobody else sees it, also not the owner of the collection.
CREATE TABLE collection_ticks (
    -- No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    place_id   UUID NOT NULL REFERENCES collection_things (id) ON DELETE CASCADE,
    ticked_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, place_id)
);

CREATE INDEX collection_ticks_place_idx ON collection_ticks (place_id);

-- Somebody opened a shared item that has more than one part. With the key, the browser gets the parts without the password
-- and without counting again. We save nothing about the person.
CREATE TABLE shared_visits (
    -- Only the browser of the visitor knows the key.
    key_hash       BYTEA PRIMARY KEY,
    shared_item_id UUID NOT NULL REFERENCES shared_items (id) ON DELETE CASCADE,
    expires_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT shared_visits_key_hash_length CHECK (octet_length(key_hash) = 32)
);

CREATE INDEX shared_visits_expires_at_idx ON shared_visits (expires_at);
CREATE INDEX shared_visits_item_idx ON shared_visits (shared_item_id);

ALTER TABLE shared_file_downloads
    -- A file in a shared collection. Then the link belongs to the collection and not to the file.
    ADD COLUMN file_id       UUID REFERENCES files (id) ON DELETE CASCADE,
    ADD COLUMN collection_id UUID,
    ADD CONSTRAINT shared_file_downloads_collection CHECK ((file_id IS NULL) = (collection_id IS NULL));

CREATE INDEX shared_file_downloads_file_idx ON shared_file_downloads (file_id) WHERE file_id IS NOT NULL;

-- What Google Web Risk said about websites in shared collections. A short link has its own answer.
CREATE TABLE website_checks (
    -- Not the address itself, because nobody needs to read here what people save.
    address_hash   BYTEA PRIMARY KEY,
    is_dangerous   BOOLEAN NOT NULL,
    check_again_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT website_checks_address_hash_length CHECK (octet_length(address_hash) = 32)
);

CREATE INDEX website_checks_check_again_at_idx ON website_checks (check_again_at);
