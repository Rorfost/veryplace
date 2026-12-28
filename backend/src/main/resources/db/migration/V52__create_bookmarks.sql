-- The private bookmarks of the users: websites that they want to find again.
CREATE TABLE bookmarks (
    id          UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id  UUID NOT NULL,
    -- Only websites, never something like "javascript:".
    url         TEXT NOT NULL,
    -- Empty when we know none. Then the user sees the name of the website.
    title       TEXT,
    -- More about the website, as plain text. Empty when there is nothing more to say.
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Empty when the bookmark is not in the trash.
    deleted_at  TIMESTAMPTZ,
    CONSTRAINT bookmarks_url_format CHECK (url ~ '^https?://[^[:space:][:cntrl:]]+$'),
    CONSTRAINT bookmarks_url_length CHECK (char_length(url) <= 2048),
    CONSTRAINT bookmarks_title_length CHECK (char_length(title) BETWEEN 1 AND 200),
    CONSTRAINT bookmarks_description_length CHECK (char_length(description) BETWEEN 1 AND 1000)
);

-- Nobody needs the same website two times. The trash does not count, so a deleted one can be saved again.
CREATE UNIQUE INDEX bookmarks_url_unique ON bookmarks (account_id, url) WHERE deleted_at IS NULL;

-- For the list of a user.
CREATE INDEX bookmarks_account_idx ON bookmarks (account_id, created_at DESC, id DESC) WHERE deleted_at IS NULL;

-- For the job that empties the trash.
CREATE INDEX bookmarks_trash_idx ON bookmarks (deleted_at) WHERE deleted_at IS NOT NULL;
