-- For blocked files of an account that is removed for good. Their link is gone too, so nobody can unblock them anymore.
ALTER TABLE blocked_files
    ADD COLUMN is_forever BOOLEAN NOT NULL DEFAULT FALSE;
