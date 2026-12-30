-- One thing can have several links, for example one for each group of people.
ALTER TABLE shared_items
    -- MAIN is the link in the share box, EXTRA is one more, and COLLECT lets people add things to a collection.
    ADD COLUMN role TEXT NOT NULL DEFAULT 'MAIN',
    -- Only the owner sees it, such as "For my class".
    ADD COLUMN label TEXT,
    -- The owner closed the whole thing. The link opens again together with it.
    ADD COLUMN closed_with_thing BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT shared_items_role CHECK (role IN ('MAIN', 'EXTRA', 'COLLECT')),
    ADD CONSTRAINT shared_items_label_length CHECK (char_length(label) BETWEEN 1 AND 60),
    ADD CONSTRAINT shared_items_more_links_need_a_thing CHECK (role = 'MAIN' OR content_id IS NOT NULL),
    ADD CONSTRAINT shared_items_only_collections_collect CHECK (role <> 'COLLECT' OR kind = 'COLLECTION');

-- Until now, only the file knew its link. Now every link knows its thing.
UPDATE shared_items i SET content_id = f.id FROM files f WHERE f.shared_item_id = i.id;

UPDATE shared_items i SET closed_with_thing = TRUE
FROM access_closed c
WHERE c.had_link AND c.item_id = i.content_id AND c.owner_id = i.account_id;

DROP INDEX shared_items_content_unique;
CREATE UNIQUE INDEX shared_items_main_link_unique ON shared_items (account_id, content_id)
    WHERE content_id IS NOT NULL AND role = 'MAIN';
CREATE UNIQUE INDEX shared_items_collect_link_unique ON shared_items (account_id, content_id) WHERE role = 'COLLECT';
CREATE INDEX shared_items_content_idx ON shared_items (content_id) WHERE content_id IS NOT NULL;

-- How other people can add things to a collection with its link of the role COLLECT.
CREATE TABLE collection_collecting (
    collection_id UUID PRIMARY KEY REFERENCES collections (id) ON DELETE CASCADE,
    needs_login   BOOLEAN NOT NULL,
    -- People who add something see the names of all things in the collection.
    shows_things  BOOLEAN NOT NULL,
    -- For each person.
    max_things    INTEGER NOT NULL,
    -- The last email about waiting things.
    emailed_at    TIMESTAMPTZ,
    CONSTRAINT collection_collecting_max_things CHECK (max_things BETWEEN 1 AND 50)
);

-- What people sent with the link. Only the owner sees it, until the owner keeps it. A file is also in the table "files".
CREATE TABLE collection_waiting_things (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    kind          TEXT NOT NULL,
    title         TEXT,
    text          TEXT,
    url           TEXT,
    file_id       UUID,
    -- Who sent it. Either an account, or a name that somebody without an account typed. An ID of only zeros is somebody
    -- who left.
    person_id     UUID,
    person_name   TEXT,
    -- Only for somebody without an account: the browser knows the key, so this person can take the thing back.
    key_hash      BYTEA,
    added_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The owner kept it. The row stays for some time, so the person sees that it arrived. It has no words anymore.
    kept_at       TIMESTAMPTZ,
    CONSTRAINT collection_waiting_things_kind CHECK (kind IN ('NOTE', 'FILE', 'BOOKMARK')),
    CONSTRAINT collection_waiting_things_person CHECK (num_nonnulls(person_id, person_name) = 1),
    CONSTRAINT collection_waiting_things_key CHECK ((person_name IS NULL) = (key_hash IS NULL)),
    CONSTRAINT collection_waiting_things_name_length CHECK (char_length(person_name) BETWEEN 1 AND 60),
    CONSTRAINT collection_waiting_things_title_length CHECK (char_length(title) BETWEEN 1 AND 255),
    CONSTRAINT collection_waiting_things_text_length CHECK (char_length(text) BETWEEN 1 AND 10000),
    CONSTRAINT collection_waiting_things_url_length CHECK (char_length(url) BETWEEN 1 AND 2048)
);

CREATE INDEX collection_waiting_things_collection_idx ON collection_waiting_things (collection_id, id);
CREATE INDEX collection_waiting_things_added_at_idx ON collection_waiting_things (added_at);
CREATE INDEX collection_waiting_things_person_idx ON collection_waiting_things (person_id) WHERE person_id IS NOT NULL;

-- Somebody without an account added it. The owner decided to keep the thing with this name.
ALTER TABLE collection_things
    ADD COLUMN added_by_name TEXT,
    ADD CONSTRAINT collection_things_added_by_name_length CHECK (char_length(added_by_name) BETWEEN 1 AND 60);
ALTER TABLE collection_history ADD COLUMN added_by_name TEXT;

-- Somebody sent it for a collection, and it is not a file of the owner yet.
ALTER TABLE files ADD COLUMN is_waiting BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX files_waiting_idx ON files (created_at) WHERE is_waiting;

ALTER TABLE notifications
    DROP CONSTRAINT notifications_kind,
    ADD CONSTRAINT notifications_kind CHECK (kind IN ('TASK_REMINDER', 'WAITING_THINGS'));
