-- For the trash of one user, the last deleted item first.
CREATE INDEX notes_trash_of_account_idx ON notes (account_id, deleted_at DESC, id DESC) WHERE deleted_at IS NOT NULL;
CREATE INDEX tasks_trash_of_account_idx ON tasks (account_id, deleted_at DESC, id DESC) WHERE deleted_at IS NOT NULL;
CREATE INDEX bookmarks_trash_of_account_idx ON bookmarks (account_id, deleted_at DESC, id DESC)
    WHERE deleted_at IS NOT NULL;
CREATE INDEX files_trash_of_account_idx ON files (account_id, deleted_at DESC, id DESC) WHERE deleted_at IS NOT NULL;

-- Files that were deleted for good within one day after their upload. They still count for how much a user can upload
-- in one day. Otherwise somebody could upload and delete the whole day.
CREATE TABLE deleted_uploads (
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    size_bytes BIGINT NOT NULL,
    -- The time of the upload.
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX deleted_uploads_account_idx ON deleted_uploads (account_id, created_at);
