-- A person can be invited by email too. As long as nobody with this email opened the thing, the row has the email and no
-- account. So the owner never learns if the email has an account here.
ALTER TABLE access_people
    ALTER COLUMN account_id DROP NOT NULL,
    ADD COLUMN email TEXT,
    -- True for somebody who opened a link with "Can edit".
    ADD COLUMN came_with_link BOOLEAN NOT NULL DEFAULT FALSE,
    -- Empty as long as the thing is new for this person.
    ADD COLUMN opened_at TIMESTAMPTZ,
    -- The row stays when the access ends. So a removed person cannot come back with the link, and "Undo" works.
    ADD COLUMN ended_by TEXT,
    ADD CONSTRAINT access_people_account_or_email CHECK (num_nonnulls(account_id, email) = 1),
    ADD CONSTRAINT access_people_ended_by CHECK (ended_by IN ('OWNER', 'PERSON')),
    ADD CONSTRAINT access_people_email_unique UNIQUE (email, owner_id, kind, item_id);

-- Nothing of a blocked person reaches this account anymore.
CREATE TABLE access_blocks (
    id         UUID PRIMARY KEY DEFAULT uuidv7(),
    account_id UUID NOT NULL,
    blocked_id UUID NOT NULL,
    blocked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT access_blocks_unique UNIQUE (account_id, blocked_id),
    CONSTRAINT access_blocks_not_myself CHECK (account_id <> blocked_id)
);

-- The owner closed a thing for everybody else, and can open it again. The people and the link stay.
CREATE TABLE access_closed (
    owner_id  UUID NOT NULL,
    kind      TEXT NOT NULL,
    item_id   UUID NOT NULL,
    -- The link was open before, so it opens again together with the thing.
    had_link  BOOLEAN NOT NULL,
    closed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (owner_id, kind, item_id)
);
