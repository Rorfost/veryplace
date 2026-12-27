-- The folders for notes. A folder is never inside another one.
CREATE TABLE note_folders (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    name       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT note_folders_name_length CHECK (char_length(name) BETWEEN 1 AND 60)
);

-- "Work" and "work" would only confuse the user.
CREATE UNIQUE INDEX note_folders_name_unique ON note_folders (account_id, lower(name));

-- Empty when the note is in no folder. Deleting a folder never deletes its notes, also not the ones in the trash.
ALTER TABLE notes ADD COLUMN folder_id UUID REFERENCES note_folders (id) ON DELETE SET NULL;

-- For the notes in a folder, in the same order as the list of all notes.
CREATE INDEX notes_folder_idx ON notes (folder_id, pinned DESC, changed_at DESC, id DESC) WHERE folder_id IS NOT NULL;
