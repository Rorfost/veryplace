ALTER TABLE notifications
    DROP CONSTRAINT notifications_kind,
    ADD CONSTRAINT notifications_kind CHECK (kind IN (
        'TASK_REMINDER', 'WAITING_THINGS', 'SURPRISE_SOON', 'WORK_GIVEN', 'WORK_REMINDER', 'WORK_DONE', 'VOTE_ENDED',
        'VOTE_REMINDER'));

-- The emails that somebody does not want. Without a row, they come.
CREATE TABLE notification_off (
    account_id UUID NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    topic      TEXT NOT NULL,
    PRIMARY KEY (account_id, topic),
    CONSTRAINT notification_off_topic CHECK (topic IN ('WORK', 'VOTES', 'WAITING_THINGS'))
);
