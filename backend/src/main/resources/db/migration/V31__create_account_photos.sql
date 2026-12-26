-- The profile photos. The picture itself is in the storage service, under storage_key.
--
-- A photo belongs to an account only through accounts.photo_id. A photo that no account uses is old, so a job deletes
-- it. This is also true when its account is gone.
CREATE TABLE account_photos (
    -- Completely random, because it is a part of the address of the photo.
    id          UUID PRIMARY KEY,
    -- Our own random name for the picture, never an address of the storage service.
    storage_key TEXT NOT NULL,
    size_bytes  INTEGER NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT account_photos_storage_key_unique UNIQUE (storage_key),
    CONSTRAINT account_photos_storage_key_format CHECK (storage_key ~ '^[0-9a-f]{32}$'),
    CONSTRAINT account_photos_size CHECK (size_bytes BETWEEN 1 AND 1048576)
);

ALTER TABLE accounts
    -- Empty when the user has no photo.
    ADD COLUMN photo_id UUID REFERENCES account_photos (id),
    ADD CONSTRAINT accounts_photo_id_unique UNIQUE (photo_id);
