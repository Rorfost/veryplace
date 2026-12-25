-- The code is the last part of the public link. Its letters and numbers are chosen in ShareCodes.
ALTER TABLE shared_items
    -- What the item is, such as LINK. The list of kinds is only in the code, because it grows with new features.
    ADD COLUMN kind TEXT NOT NULL,
    ADD COLUMN code TEXT NOT NULL,
    ADD CONSTRAINT shared_items_code_unique UNIQUE (code),
    ADD CONSTRAINT shared_items_code_format CHECK (code ~ '^[2-9bcdfghjkmnpqrstvwxyz]{8,32}$');

-- The content of a shared item of the kind LINK. The rules, such as an end date, are in shared_items.
CREATE TABLE short_links (
    shared_item_id UUID PRIMARY KEY REFERENCES shared_items (id) ON DELETE CASCADE,
    -- The page that opens. Only websites, never something like "javascript:".
    target_url     TEXT NOT NULL,
    CONSTRAINT short_links_target_url_format CHECK (target_url ~ '^https?://[^[:space:][:cntrl:]]+$'),
    CONSTRAINT short_links_target_url_length CHECK (char_length(target_url) <= 2048)
);
