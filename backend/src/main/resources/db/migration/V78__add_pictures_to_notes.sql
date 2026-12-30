-- A picture that is inside of something else, such as a note. It uses the space of its owner, but is not in the list of
-- files. When nothing uses it any more, a job deletes it.
ALTER TABLE files ADD COLUMN is_part BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX files_parts_idx ON files (id) WHERE is_part;

-- Which notes may show a picture. The text of the note says where it is.
CREATE TABLE note_pictures (
    note_id     UUID NOT NULL REFERENCES notes (id) ON DELETE CASCADE,
    -- The picture itself is in "files".
    picture_id  UUID NOT NULL,
    PRIMARY KEY (note_id, picture_id)
);
CREATE INDEX note_pictures_picture_idx ON note_pictures (picture_id);

-- The page of a visitor puts this key into the address of a picture. It opens only pictures, so the key to everything
-- else is never in an address.
ALTER TABLE shared_visits ADD COLUMN picture_key_hash BYTEA UNIQUE;
