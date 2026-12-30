-- When the thing in this place was new or changed for the last time, and by whom. Empty for the owner.
ALTER TABLE collection_things
    ADD COLUMN news_at TIMESTAMPTZ,
    ADD COLUMN news_by UUID;
UPDATE collection_things SET news_at = added_at, news_by = added_by;
ALTER TABLE collection_things
    ALTER COLUMN news_at SET NOT NULL,
    ALTER COLUMN news_at SET DEFAULT now();

-- Who wants an email when something is new. The owner sees only how many people follow.
CREATE TABLE collection_followers (
    id             UUID PRIMARY KEY DEFAULT uuidv7(),
    collection_id  UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE,
    account_id     UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    -- The link that this person used. Empty for somebody in the list of people.
    link_id        UUID,
    followed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The person knows everything until this moment.
    told_until     TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_email_at  TIMESTAMPTZ,
    -- Every email has it, so one click without a login is enough to stop.
    stop_key       TEXT NOT NULL UNIQUE,
    UNIQUE (collection_id, account_id)
);
CREATE INDEX collection_followers_account_idx ON collection_followers (account_id);

ALTER TABLE notifications
    DROP CONSTRAINT notifications_kind,
    ADD CONSTRAINT notifications_kind CHECK (kind IN (
        'TASK_REMINDER', 'WAITING_THINGS', 'SURPRISE_SOON', 'WORK_GIVEN', 'WORK_REMINDER', 'WORK_DONE', 'VOTE_ENDED',
        'VOTE_REMINDER', 'COLLECTION_NEWS'));
ALTER TABLE notification_off
    DROP CONSTRAINT notification_off_topic,
    ADD CONSTRAINT notification_off_topic CHECK (topic IN ('WORK', 'VOTES', 'WAITING_THINGS', 'FOLLOWS'));
