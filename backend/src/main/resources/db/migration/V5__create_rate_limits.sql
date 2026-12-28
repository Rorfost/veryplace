-- Counts how often someone did something, such as signing up. Bucket4j writes and reads these rows.
CREATE TABLE rate_limits (
    -- SHA-256 of the limit together with the network address or account ID.
    id         BYTEA PRIMARY KEY,
    -- In the format of Bucket4j. Empty for a short moment, while the row is created.
    state      BYTEA,
    -- Milliseconds since 1970, because Bucket4j needs this format. After this time the row means nothing.
    expires_at BIGINT
);

CREATE INDEX rate_limits_expires_at_idx ON rate_limits (expires_at);
