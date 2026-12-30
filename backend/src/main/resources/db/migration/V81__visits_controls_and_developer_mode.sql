-- How often a browser opened VeryPlace, as totals of a day in UTC. There is no address, no ID and no time, so nobody can
-- find a person in here.
CREATE TABLE visits (
    day    DATE NOT NULL,
    area   TEXT NOT NULL,
    device TEXT NOT NULL,
    source TEXT NOT NULL,
    count  BIGINT NOT NULL,

    PRIMARY KEY (day, area, device, source)
);

-- How many users opened VeryPlace on a day. The account itself knows only its last day.
CREATE TABLE active_users (
    day   DATE PRIMARY KEY,
    count BIGINT NOT NULL
);

ALTER TABLE daily_numbers
    ADD COLUMN visits          BIGINT,
    ADD COLUMN active_users    BIGINT,
    ADD COLUMN new_collections BIGINT,
    ADD COLUMN new_notes       BIGINT,
    ADD COLUMN new_files       BIGINT,
    ADD COLUMN new_tasks       BIGINT,
    ADD COLUMN new_bookmarks   BIGINT;

-- For the days before this change we can still count what is left.
UPDATE daily_numbers d SET
    new_collections = (SELECT count(*) FROM collections c WHERE (c.created_at AT TIME ZONE 'UTC')::date = d.day),
    new_notes       = (SELECT count(*) FROM notes n       WHERE (n.created_at AT TIME ZONE 'UTC')::date = d.day),
    new_files       = (SELECT count(*) FROM files f       WHERE (f.created_at AT TIME ZONE 'UTC')::date = d.day),
    new_tasks       = (SELECT count(*) FROM tasks t       WHERE (t.created_at AT TIME ZONE 'UTC')::date = d.day),
    new_bookmarks   = (SELECT count(*) FROM bookmarks b   WHERE (b.created_at AT TIME ZONE 'UTC')::date = d.day);

-- Parts of the app that the admin turned off. A part without a row is on.
CREATE TABLE switched_off (
    name       TEXT PRIMARY KEY,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- The message of the admin to everybody. There is only one at a time.
CREATE TABLE announcement (
    is_only     BOOLEAN PRIMARY KEY DEFAULT TRUE CHECK (is_only),
    kind        TEXT NOT NULL,
    text        TEXT NOT NULL CHECK (length(text) BETWEEN 1 AND 300),
    -- Empty when it stays until the admin removes it.
    shown_until TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Only for users who have another limit than everybody else.
CREATE TABLE storage_limits (
    account_id UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    max_bytes  BIGINT NOT NULL CHECK (max_bytes >= 0)
);

ALTER TABLE account_settings ADD COLUMN developer_mode BOOLEAN NOT NULL DEFAULT FALSE;
