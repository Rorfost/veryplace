ALTER TABLE notes
    -- Who wrote the text that is in the note now. Empty for the owner. An ID of only zeros is somebody who left.
    ADD COLUMN written_by UUID;

CREATE INDEX notes_written_by_idx ON notes (written_by) WHERE written_by IS NOT NULL;

-- A text that a newer one replaced. So the owner can bring it back.
CREATE TABLE note_versions (
    id                UUID PRIMARY KEY DEFAULT uuidv7(),
    note_id           UUID NOT NULL REFERENCES notes (id) ON DELETE CASCADE,
    title             TEXT,
    content           JSONB NOT NULL,
    text              TEXT NOT NULL,
    -- The same as in the table of the notes.
    written_by        UUID,
    written_at        TIMESTAMPTZ NOT NULL,
    replaced_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The last text of one person before another person changed it. When there are too many versions, these go last.
    replaced_by_other BOOLEAN NOT NULL
);

CREATE INDEX note_versions_note_idx ON note_versions (note_id, replaced_at DESC);

-- For the job that deletes old versions.
CREATE INDEX note_versions_replaced_at_idx ON note_versions (replaced_at);
CREATE INDEX note_versions_written_by_idx ON note_versions (written_by) WHERE written_by IS NOT NULL;
