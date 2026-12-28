-- Which bookmark has which tag. Also for bookmarks in the trash, so a restored bookmark has its tags again.
CREATE TABLE bookmark_tags (
    bookmark_id UUID NOT NULL REFERENCES bookmarks (id) ON DELETE CASCADE,
    -- No foreign key, because tags belongs to another module. It tells us when a tag is deleted.
    tag_id      UUID NOT NULL,
    PRIMARY KEY (bookmark_id, tag_id)
);

-- For the bookmarks with a tag.
CREATE INDEX bookmark_tags_tag_idx ON bookmark_tags (tag_id);
