ALTER TABLE files
    -- The rules of the link to this file, in shared_items. Empty when the file is private. No foreign key, because
    -- shared_items belongs to another module.
    ADD COLUMN shared_item_id UUID,
    -- One file has at most one link.
    ADD CONSTRAINT files_shared_item_id_unique UNIQUE (shared_item_id);

-- A visitor who opened a shared file gets a key for the download, which works for some minutes.
CREATE TABLE shared_file_downloads (
    -- SHA-256 of the key. Only the browser of the visitor has the key itself.
    key_hash       BYTEA PRIMARY KEY,
    shared_item_id UUID NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT shared_file_downloads_key_hash_length CHECK (octet_length(key_hash) = 32)
);

-- For the job that deletes old keys.
CREATE INDEX shared_file_downloads_expires_at_idx ON shared_file_downloads (expires_at);
