-- VeryPlace stopped the item, for example because of phishing. The owner cannot undo this. It is not the same as
-- turned_off_at, which belongs to the owner. Both columns are empty when the item is not blocked.
ALTER TABLE shared_items
    ADD COLUMN blocked_at TIMESTAMPTZ,
    -- Such as SPAM. The list of reasons is only in the code.
    ADD COLUMN block_reason TEXT,
    ADD CONSTRAINT shared_items_block_has_reason CHECK ((blocked_at IS NULL) = (block_reason IS NULL));
