-- What users tell us about VeryPlace: problems, ideas and everything else. Only the admin may read it.
CREATE TABLE feedback (
    id            UUID PRIMARY KEY,
    -- Who sent it. No foreign key, because accounts belongs to another module.
    account_id    UUID NOT NULL,
    kind          TEXT NOT NULL,
    message       TEXT NOT NULL,
    -- Where the user was, such as "/links". Never save what comes after "?" or "#", because it can be a secret.
    page          TEXT,
    -- Such as "Chrome" and "Windows". Empty when we do not know them.
    browser       TEXT,
    system        TEXT,
    -- In pixels, to see a problem in the same size.
    window_width  INTEGER,
    window_height INTEGER,
    created_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT feedback_kind_known CHECK (kind IN ('PROBLEM', 'IDEA', 'OTHER')),
    CONSTRAINT feedback_message_length CHECK (char_length(message) BETWEEN 1 AND 5000),
    CONSTRAINT feedback_page_is_only_a_path CHECK (page ~ '^/[^?#]*$' AND char_length(page) <= 500)
);

-- For the job that deletes old rows.
CREATE INDEX feedback_created_at_idx ON feedback (created_at);

-- For everything that one user sent.
CREATE INDEX feedback_account_id_idx ON feedback (account_id);
