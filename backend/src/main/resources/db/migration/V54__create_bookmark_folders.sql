-- The folders for bookmarks. A folder is never inside another one.
CREATE TABLE bookmark_folders (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    name       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT bookmark_folders_name_length CHECK (char_length(name) BETWEEN 1 AND 60)
);

-- "Work" and "work" would only confuse the user.
CREATE UNIQUE INDEX bookmark_folders_name_unique ON bookmark_folders (account_id, lower(name));

-- Empty when the bookmark is in no folder. Deleting a folder never deletes its bookmarks, also not the ones in the trash.
ALTER TABLE bookmarks ADD COLUMN folder_id UUID REFERENCES bookmark_folders (id) ON DELETE SET NULL;

-- For the bookmarks in a folder, in the same order as the list of all bookmarks.
CREATE INDEX bookmarks_folder_idx ON bookmarks (folder_id, created_at DESC, id DESC) WHERE folder_id IS NOT NULL;
