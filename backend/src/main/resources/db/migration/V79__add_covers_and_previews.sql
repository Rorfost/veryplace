-- How a collection looks: as a list or with large pictures.
ALTER TABLE collections
    ADD COLUMN look             TEXT NOT NULL DEFAULT 'LIST',
    -- The cover is one of our patterns or an own picture. Empty without a cover.
    ADD COLUMN cover_pattern    TEXT,
    -- The picture itself is in "files".
    ADD COLUMN cover_picture_id UUID UNIQUE,
    ADD CONSTRAINT collections_look CHECK (look IN ('LIST', 'GALLERY')),
    ADD CONSTRAINT collections_cover_pattern
        CHECK (cover_pattern IN ('FAN', 'FALLING', 'ROW', 'CIRCLE', 'WAVES', 'LEAF')),
    ADD CONSTRAINT collections_one_cover CHECK (cover_pattern IS NULL OR cover_picture_id IS NULL);

-- A small copy of each picture, so a page with many pictures does not load the large ones. Copies of a file have the
-- same content, so they share it.
CREATE TABLE file_previews (
    id          UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The "storage_key" of the file.
    content_key TEXT NOT NULL UNIQUE,
    -- Empty when we cannot make one, so nobody tries it again.
    storage_key TEXT,
    size_bytes  BIGINT NOT NULL DEFAULT 0,
    -- False while the content is on its way to the storage.
    is_ready    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
