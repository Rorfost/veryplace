-- The words of a note for the search, made by the database after each change. "simple" keeps every word as it is, so it
-- works the same way for English, Hindi and Gujarati. The words of the title have the weight A.
--
-- The signs become spaces first. Otherwise "sea/view" would be one word, and nobody could find it with "view".
-- SearchWords.java does the same with what the user types.
--
-- It has no index of its own. The search looks only through the notes of one user, which takes about 10 ms for 500 notes
-- and 0.2 seconds for 10,000. An index would have to change with every autosave.
ALTER TABLE notes ADD COLUMN search_words TSVECTOR NOT NULL GENERATED ALWAYS AS (
    setweight(
        to_tsvector('simple', translate(coalesce(title, ''), '!"#$%&''()*+,-./:;<=>?@[\]^_`{|}~', repeat(' ', 32))), 'A')
    || to_tsvector('simple', translate(text, '!"#$%&''()*+,-./:;<=>?@[\]^_`{|}~', repeat(' ', 32)))
) STORED;
