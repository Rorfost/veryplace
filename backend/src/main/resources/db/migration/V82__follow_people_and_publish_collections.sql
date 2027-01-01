-- When the owner put the collection on the page "Discover". Empty for a collection that only people with the link find.
ALTER TABLE collections ADD COLUMN published_at TIMESTAMPTZ;
CREATE INDEX collections_published_idx ON collections (published_at DESC, id DESC)
    WHERE published_at IS NOT NULL AND deleted_at IS NULL;

-- Who follows whom. Everybody sees the numbers, and only the followed person sees the names.
CREATE TABLE people_followers (
    id          UUID PRIMARY KEY DEFAULT uuidv7(),
    -- Who follows.
    account_id  UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    followed_id UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    followed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (account_id, followed_id),
    CHECK (account_id <> followed_id)
);
CREATE INDEX people_followers_followed_idx ON people_followers (followed_id, id DESC);

-- Who said thank you for a public collection. One person counts one time.
CREATE TABLE collection_thanks (
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    account_id    UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    thanked_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (collection_id, account_id)
);
CREATE INDEX collection_thanks_account_idx ON collection_thanks (account_id);

-- Who saved an own copy of a collection. Only for the number, so one person counts one time.
CREATE TABLE collection_saves (
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    account_id    UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    saved_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (collection_id, account_id)
);
CREATE INDEX collection_saves_account_idx ON collection_saves (account_id);

-- A profile now starts as a grid of covers. The old cards had no pictures, so an old choice was about something else.
ALTER TABLE profiles ALTER COLUMN layout SET DEFAULT 'CARDS';
UPDATE profiles SET layout = 'CARDS';

-- What the owner and the invited people say about a collection. Visitors with a link never see it.
CREATE TABLE collection_comments (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    account_id    UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    text          TEXT NOT NULL CHECK (length(text) BETWEEN 1 AND 1000),
    written_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX collection_comments_collection_idx ON collection_comments (collection_id, id DESC);
CREATE INDEX collection_comments_account_idx ON collection_comments (account_id);
