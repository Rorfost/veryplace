-- Several files can have the same content in the storage: the original, and the copies that other users saved. The content
-- goes with the last one of them.
ALTER TABLE files
    DROP CONSTRAINT files_storage_key_unique,
    -- Nobody uploaded it. So it needs no new space in the storage, and does not count for the uploads of the day.
    ADD COLUMN is_copy BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX files_storage_key_idx ON files (storage_key);

-- The things that nobody may save as an own copy. Without a row, everybody who can open the thing may do it.
CREATE TABLE access_copies_off (
    owner_id  UUID NOT NULL,
    kind      TEXT NOT NULL,
    item_id   UUID NOT NULL,
    PRIMARY KEY (owner_id, item_id)
);
