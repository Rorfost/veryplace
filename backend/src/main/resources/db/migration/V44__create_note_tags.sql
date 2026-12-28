-- Which note has which tag. Also for notes in the trash, so a restored note has its tags again.
CREATE TABLE note_tags (
    note_id UUID NOT NULL REFERENCES notes (id) ON DELETE CASCADE,
    -- No foreign key, because tags belongs to another module. It tells us when a tag is deleted.
    tag_id  UUID NOT NULL,
    PRIMARY KEY (note_id, tag_id)
);

-- For the notes with a tag.
CREATE INDEX note_tags_tag_idx ON note_tags (tag_id);
