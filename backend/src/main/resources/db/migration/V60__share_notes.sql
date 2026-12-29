ALTER TABLE shared_items
    -- The thing that the link opens, such as a note. Its module has the content. Empty for a link, a text, a secret and a
    -- file, because their own tables hold the ID of this row. No foreign key, because the thing belongs to another module.
    ADD COLUMN content_id UUID;

-- One thing has at most one link. The owner is a part of it, so nobody can take the link of a thing that is gone.
CREATE UNIQUE INDEX shared_items_content_unique ON shared_items (account_id, content_id) WHERE content_id IS NOT NULL;
