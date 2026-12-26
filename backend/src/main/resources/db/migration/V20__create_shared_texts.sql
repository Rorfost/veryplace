-- The content of a shared item of the kind TEXT. The rules, such as an end date, are in shared_items.
CREATE TABLE shared_texts (
    shared_item_id UUID PRIMARY KEY REFERENCES shared_items (id) ON DELETE CASCADE,
    -- Empty when the text has no title.
    title          TEXT,
    content        TEXT NOT NULL,
    -- How the page shows the text, such as CODE. The list of formats is only in the code.
    format         TEXT NOT NULL,
    CONSTRAINT shared_texts_title_length CHECK (char_length(title) BETWEEN 1 AND 100),
    CONSTRAINT shared_texts_content_length CHECK (char_length(content) BETWEEN 1 AND 100000)
);
