-- Who put the thing into the collection. Empty for the owner. An ID of only zeros is somebody who left.
ALTER TABLE collection_things ADD COLUMN added_by UUID;

CREATE INDEX collection_things_added_by_idx ON collection_things (added_by) WHERE added_by IS NOT NULL;

-- What happened in a collection. Never a name or a text, only which thing it was. Kept for 90 days.
CREATE TABLE collection_history (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    -- Who did it. Empty for the owner. An ID of only zeros is somebody who left.
    person_id     UUID,
    action        TEXT NOT NULL,
    kind          TEXT NOT NULL,
    -- No foreign key, because the thing belongs to another module.
    thing_id      UUID NOT NULL,
    happened_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Only for something that was taken out: the place that it had, so it can go back there.
    place_id      UUID,
    section_id    UUID REFERENCES collection_sections (id) ON DELETE SET NULL,
    position      INTEGER,
    is_private    BOOLEAN,
    added_by      UUID,
    CONSTRAINT collection_history_action CHECK (action IN ('ADDED', 'CHANGED', 'TAKEN_OUT')),
    CONSTRAINT collection_history_place CHECK (
        (action = 'TAKEN_OUT') = (place_id IS NOT NULL AND position IS NOT NULL AND is_private IS NOT NULL))
);

CREATE INDEX collection_history_collection_idx ON collection_history (collection_id, id DESC);

-- For the job that deletes old entries.
CREATE INDEX collection_history_happened_at_idx ON collection_history (happened_at);
CREATE INDEX collection_history_person_idx ON collection_history (person_id) WHERE person_id IS NOT NULL;
CREATE INDEX collection_history_added_by_idx ON collection_history (added_by) WHERE added_by IS NOT NULL;
CREATE INDEX collection_history_section_idx ON collection_history (section_id) WHERE section_id IS NOT NULL;

ALTER TABLE files
    -- Who uploaded it into a collection of the owner. Empty for the owner. An ID of only zeros is somebody who left.
    ADD COLUMN added_by UUID;

CREATE INDEX files_added_by_idx ON files (added_by) WHERE added_by IS NOT NULL;

ALTER TABLE bookmarks
    -- Somebody else saved it in a collection of the owner. Then the same website can be here a second time. Otherwise
    -- the other person would find out that the owner has it already.
    ADD COLUMN added_by_other BOOLEAN NOT NULL DEFAULT FALSE;

DROP INDEX bookmarks_url_unique;
CREATE UNIQUE INDEX bookmarks_url_unique ON bookmarks (account_id, url) WHERE deleted_at IS NULL AND NOT added_by_other;
