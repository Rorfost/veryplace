-- The private notes of the users.
CREATE TABLE notes (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner. No foreign key, because accounts belongs to another module.
    account_id UUID NOT NULL,
    -- Empty when the note has no title.
    title      TEXT,
    -- The text with its format, as the editor of the website makes it. The backend checks every part before.
    content    JSONB NOT NULL,
    -- The same text without a format, for the search and for lists. The backend makes it from the content.
    text       TEXT NOT NULL,
    -- True keeps the note at the top of the list.
    pinned     BOOLEAN NOT NULL DEFAULT false,
    -- One more after each new title or text. So nobody overwrites a text that is newer than the one they saw.
    version    INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The last new title or text.
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Empty when the note is not in the trash.
    deleted_at TIMESTAMPTZ,
    CONSTRAINT notes_title_length CHECK (char_length(title) BETWEEN 1 AND 200),
    CONSTRAINT notes_content_is_object CHECK (jsonb_typeof(content) = 'object'),
    CONSTRAINT notes_text_length CHECK (char_length(text) <= 100000),
    CONSTRAINT notes_version CHECK (version >= 1)
);

-- For the list of a user: first the pinned notes, then the ones that changed last.
CREATE INDEX notes_account_idx ON notes (account_id, pinned DESC, changed_at DESC, id DESC) WHERE deleted_at IS NULL;

-- For the job that empties the trash.
CREATE INDEX notes_trash_idx ON notes (deleted_at) WHERE deleted_at IS NOT NULL;
