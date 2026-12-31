-- People decide something together in a collection.
CREATE TABLE votes (
    id                  UUID PRIMARY KEY DEFAULT uuidv7(),
    -- The owner of the collection. The vote belongs to this account, also when an editor started it.
    account_id          UUID NOT NULL,
    collection_id       UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    -- The editor who started it. NULL for the owner.
    started_by          UUID,
    -- THINGS are the ones in the collection, or only the ones of a section. ANSWERS are in "vote_answers".
    about               TEXT NOT NULL,
    section_id          UUID REFERENCES collection_sections (id) ON DELETE SET NULL,
    question            TEXT NOT NULL,
    way                 TEXT NOT NULL,
    -- Only for CHOOSE.
    max_choices         INTEGER NOT NULL DEFAULT 1,
    ends_at             TIMESTAMPTZ,
    ended_at            TIMESTAMPTZ,
    shows_names         BOOLEAN NOT NULL,
    shows_result        TEXT NOT NULL,
    -- Also for visitors without a login.
    visitors_see_result BOOLEAN NOT NULL DEFAULT FALSE,
    -- Only the people in the list of the collection can vote.
    only_people         BOOLEAN NOT NULL DEFAULT FALSE,
    people_add_answers  BOOLEAN NOT NULL DEFAULT FALSE,
    -- What the owner decided: an answer, or a place in the collection.
    chosen_id           UUID,
    -- Only after the end of a vote without names. Then nobody can find out anymore who chose what.
    numbers             JSONB,
    voters              INTEGER,
    -- The owner can remind the others once.
    reminded_at         TIMESTAMPTZ,
    reminders_wait      BOOLEAN NOT NULL DEFAULT FALSE,
    -- The owner gets an email about the end.
    tells_end           BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at          TIMESTAMPTZ,
    CONSTRAINT votes_about CHECK (about IN ('THINGS', 'ANSWERS')),
    CONSTRAINT votes_way CHECK (way IN ('HEARTS', 'CHOOSE', 'YES_MAYBE_NO')),
    CONSTRAINT votes_shows_result CHECK (shows_result IN ('ALWAYS', 'AFTER_VOTE', 'AT_END')),
    CONSTRAINT votes_question_length CHECK (char_length(question) BETWEEN 1 AND 200),
    CONSTRAINT votes_max_choices CHECK (max_choices BETWEEN 1 AND 30),
    CONSTRAINT votes_numbers_only_without_names CHECK (numbers IS NULL OR (ended_at IS NOT NULL AND NOT shows_names))
);

CREATE INDEX votes_collection_idx ON votes (collection_id, id);
CREATE INDEX votes_account_idx ON votes (account_id);
CREATE INDEX votes_open_idx ON votes (ends_at) WHERE ended_at IS NULL AND ends_at IS NOT NULL;
CREATE INDEX votes_deleted_idx ON votes (deleted_at) WHERE deleted_at IS NOT NULL;

CREATE TABLE vote_answers (
    id       UUID PRIMARY KEY DEFAULT uuidv7(),
    vote_id  UUID NOT NULL REFERENCES votes (id) ON DELETE CASCADE,
    text     TEXT NOT NULL,
    -- Only for an answer that is a day.
    day      DATE,
    -- NULL for the one who started the vote.
    added_by UUID,
    CONSTRAINT vote_answers_text_length CHECK (char_length(text) BETWEEN 1 AND 120)
);

CREATE UNIQUE INDEX vote_answers_text_unique ON vote_answers (vote_id, lower(text));

-- One row for each person. So the database refuses a second vote, also when two clicks come at the same moment.
CREATE TABLE vote_ballots (
    vote_id    UUID NOT NULL REFERENCES votes (id) ON DELETE CASCADE,
    -- For somebody who left VeryPlace, a random ID that belongs to nobody.
    account_id UUID NOT NULL,
    -- The link that this person used. NULL for the owner and the people in the list.
    link_id    UUID,
    -- For each chosen answer: YES, MAYBE or NO. The ID of an answer, or of a place in the collection.
    choices    JSONB NOT NULL,
    voted_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (vote_id, account_id)
);

CREATE INDEX vote_ballots_account_idx ON vote_ballots (account_id);
