-- The public page of a user at /u/username. Without a row, the user never changed anything, and the page is off. The name,
-- the username and the photo belong to the module account.
CREATE TABLE profiles (
    account_id   UUID PRIMARY KEY,
    is_on        BOOLEAN NOT NULL DEFAULT FALSE,
    -- A short text about the user.
    about        TEXT,
    shows_photo  BOOLEAN NOT NULL DEFAULT TRUE,
    layout       TEXT NOT NULL DEFAULT 'LIST',
    -- The shared things come before the links.
    things_first BOOLEAN NOT NULL DEFAULT FALSE,
    -- VeryPlace stopped the page. The user cannot change this.
    blocked_at   TIMESTAMPTZ,
    block_reason TEXT,
    CONSTRAINT profiles_about_length CHECK (length(about) BETWEEN 1 AND 300),
    CONSTRAINT profiles_layout_known CHECK (layout IN ('LIST', 'CARDS')),
    CONSTRAINT profiles_block_reason CHECK ((blocked_at IS NULL) = (block_reason IS NULL))
);

-- Other pages of the user, such as GitHub, and also an email address.
CREATE TABLE profile_links (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    account_id UUID NOT NULL REFERENCES profiles (account_id) ON DELETE CASCADE,
    -- Such as https://github.com/raj or mailto:raj@example.com
    url        TEXT NOT NULL,
    -- Empty when the page shows the name of the website.
    label      TEXT,
    position   INTEGER NOT NULL,
    CONSTRAINT profile_links_url_format CHECK (url ~ '^(https?://|mailto:)' AND length(url) <= 500),
    CONSTRAINT profile_links_label_length CHECK (length(label) BETWEEN 1 AND 40)
);

CREATE INDEX profile_links_account_id_idx ON profile_links (account_id, position);

-- What the user shows on the page. It is the link and not the thing: when the user deletes the link and makes a new one for
-- a friend, the thing must not be public again by itself.
CREATE TABLE profile_things (
    account_id UUID NOT NULL REFERENCES profiles (account_id) ON DELETE CASCADE,
    -- No foreign keys to the link and the thing, because they belong to other modules.
    link_id    UUID NOT NULL,
    kind       TEXT NOT NULL,
    thing_id   UUID NOT NULL,
    position   INTEGER NOT NULL,
    PRIMARY KEY (account_id, link_id),
    CONSTRAINT profile_things_kind_known CHECK (kind IN ('COLLECTION', 'NOTE', 'FILE', 'LINK', 'TEXT'))
);
