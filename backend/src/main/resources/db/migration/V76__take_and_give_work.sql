-- Who does what in a collection. It belongs to the place of a thing and not to the thing, because every kind of thing works.
ALTER TABLE collections
    -- OFF: only the owner and editors give work. OPEN: everybody can take something. SECRET and SECRET_COUNT: a wish list,
    -- where the owner sees nothing, or only that something is taken.
    ADD COLUMN taking          TEXT NOT NULL DEFAULT 'OFF',
    -- What somebody finished waits until the owner looks at it.
    ADD COLUMN checks_work     BOOLEAN NOT NULL DEFAULT FALSE,
    -- One email each day about finished work.
    ADD COLUMN tells_work_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN work_told_at    TIMESTAMPTZ,
    ADD CONSTRAINT collections_taking CHECK (taking IN ('OFF', 'OPEN', 'SECRET', 'SECRET_COUNT'));

-- Only for places with their own rules. Without a row, one person can take the thing, and it has no last day.
CREATE TABLE collection_work_places (
    -- No reference to "collection_things", because a thing that comes back gets the same place again.
    place_id      UUID PRIMARY KEY,
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    places        INTEGER NOT NULL,
    -- A task has its own date.
    until_day     DATE,
    CONSTRAINT collection_work_places_places CHECK (places BETWEEN 1 AND 50)
);

CREATE INDEX collection_work_places_collection_idx ON collection_work_places (collection_id);

CREATE TABLE collection_work (
    id            UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    place_id      UUID NOT NULL,
    -- For somebody who left VeryPlace, a random ID that belongs to nobody.
    account_id    UUID NOT NULL,
    -- The link that this person used. NULL for the owner and the people in the list.
    link_id       UUID,
    -- NULL when the person took it.
    given_by      UUID,
    -- From the person who gave it, such as "Please before Friday".
    note          TEXT,
    state         TEXT NOT NULL DEFAULT 'TAKEN',
    -- What is missing, from the person who checked it.
    answer        TEXT,
    remind_at     TIMESTAMPTZ,
    taken_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    done_at       TIMESTAMPTZ,
    -- The email about given work.
    emailed_at    TIMESTAMPTZ,
    CONSTRAINT collection_work_state CHECK (state IN ('TAKEN', 'WAITING', 'DONE')),
    CONSTRAINT collection_work_note_length CHECK (char_length(note) BETWEEN 1 AND 200),
    CONSTRAINT collection_work_answer_length CHECK (char_length(answer) BETWEEN 1 AND 200),
    CONSTRAINT collection_work_one_place_for_each UNIQUE (place_id, account_id)
);

CREATE INDEX collection_work_collection_idx ON collection_work (collection_id);
CREATE INDEX collection_work_account_idx ON collection_work (account_id);
CREATE INDEX collection_work_remind_idx ON collection_work (remind_at) WHERE remind_at IS NOT NULL;
CREATE INDEX collection_work_given_idx ON collection_work (taken_at) WHERE given_by IS NOT NULL AND emailed_at IS NULL;
