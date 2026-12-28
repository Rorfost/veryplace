-- The words of an item for the search, as V45__add_note_search.sql explains them. The words of its name have the
-- weight A. Every kind of item uses this function, so the same word finds all of them.
CREATE FUNCTION to_search_words(name TEXT, text TEXT) RETURNS TSVECTOR
LANGUAGE sql IMMUTABLE PARALLEL SAFE
RETURN setweight(
        to_tsvector('simple', translate(coalesce(name, ''), '!"#$%&''()*+,-./:;<=>?@[\]^_`{|}~', repeat(' ', 32))), 'A')
    || to_tsvector('simple', translate(coalesce(text, ''), '!"#$%&''()*+,-./:;<=>?@[\]^_`{|}~', repeat(' ', 32)));

-- Only items with a long text keep their words. A short name, such as the name of a file, is fast enough without.
ALTER TABLE tasks ADD COLUMN search_words TSVECTOR NOT NULL
    GENERATED ALWAYS AS (to_search_words(title, description)) STORED;

ALTER TABLE bookmarks ADD COLUMN search_words TSVECTOR NOT NULL
    GENERATED ALWAYS AS (to_search_words(coalesce(title, url), url || ' ' || coalesce(description, ''))) STORED;

ALTER TABLE shared_texts ADD COLUMN search_words TSVECTOR NOT NULL
    GENERATED ALWAYS AS (to_search_words(title, content)) STORED;
