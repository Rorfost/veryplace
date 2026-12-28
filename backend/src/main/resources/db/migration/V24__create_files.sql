-- The files that users upload. The content is in the storage service, under storage_key.
CREATE TABLE files (
    id           UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id   UUID NOT NULL,
    -- Our own random name for the content, never an address of the storage service.
    storage_key  TEXT NOT NULL,
    -- As the owner sees it. Two files can have the same name.
    name         TEXT NOT NULL,
    -- What the browser said, such as image/png. Never trust it.
    content_type TEXT NOT NULL,
    size_bytes   BIGINT NOT NULL,
    sha256       BYTEA NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Empty while the content is on its way to the storage. Nobody sees the file before.
    uploaded_at  TIMESTAMPTZ,
    -- Empty when the file is not in the trash.
    deleted_at   TIMESTAMPTZ,
    CONSTRAINT files_storage_key_unique UNIQUE (storage_key),
    CONSTRAINT files_storage_key_format CHECK (storage_key ~ '^[0-9a-f]{32}$'),
    CONSTRAINT files_name_length CHECK (char_length(name) BETWEEN 1 AND 255),
    CONSTRAINT files_content_type_length CHECK (char_length(content_type) BETWEEN 1 AND 255),
    CONSTRAINT files_size CHECK (size_bytes BETWEEN 1 AND 20971520),
    CONSTRAINT files_sha256_length CHECK (octet_length(sha256) = 32),
    CONSTRAINT files_only_complete_ones_in_trash CHECK (deleted_at IS NULL OR uploaded_at IS NOT NULL)
);

-- For the list of a user, newest first.
CREATE INDEX files_account_idx ON files (account_id, id) WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL;

-- For counting how much a user uploaded in the last day. Files in the trash count too.
CREATE INDEX files_uploads_idx ON files (account_id, created_at);
