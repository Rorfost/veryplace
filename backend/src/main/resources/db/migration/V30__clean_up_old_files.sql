-- For the jobs that delete uploads that never arrived, and files whose time in the trash is over.
CREATE INDEX files_failed_uploads_idx ON files (created_at) WHERE uploaded_at IS NULL;
CREATE INDEX files_trash_idx ON files (deleted_at) WHERE deleted_at IS NOT NULL;

-- A blocked file leaves the trash like every other one. Only its checksum stays, so nobody can share the same content
-- again. It counts as long as the link is blocked.
CREATE TABLE blocked_files (
    -- The blocked link. No foreign key, because shared_items belongs to another module.
    shared_item_id UUID PRIMARY KEY,
    sha256         BYTEA NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT blocked_files_sha256_length CHECK (octet_length(sha256) = 32)
);

CREATE INDEX blocked_files_sha256_idx ON blocked_files (sha256);
