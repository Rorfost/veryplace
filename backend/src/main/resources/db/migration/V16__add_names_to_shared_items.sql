-- The name that a user chose, such as "my-trip" in the link /s/raj/my-trip. The username is not saved here, so the link
-- works with every username that the owner ever had. Empty when the item only has its code.
ALTER TABLE shared_items
    ADD COLUMN name TEXT,
    ADD CONSTRAINT shared_items_name_unique UNIQUE (account_id, name),
    ADD CONSTRAINT shared_items_name_format CHECK (name ~ '^[a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?$');
