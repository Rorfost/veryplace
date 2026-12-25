-- How often people opened a shared item, for the numbers that its owner sees. One row counts everyone who came in the same
-- 15 minutes, from the same website and with the same kind of device. Never save anything about one visitor here, such as
-- a network (IP) address, a country or an account.
CREATE TABLE open_counts (
    shared_item_id UUID NOT NULL REFERENCES shared_items (id) ON DELETE CASCADE,
    -- The start of the 15 minutes, such as 10:45. The days of every time zone start at one of these moments.
    starts_at      TIMESTAMPTZ NOT NULL,
    -- Only the domain, such as "instagram.com". An empty text when we do not know it.
    website        TEXT NOT NULL,
    -- Such as PHONE. The list of devices is only in the code.
    device         TEXT NOT NULL,
    opens          BIGINT NOT NULL,
    PRIMARY KEY (shared_item_id, starts_at, website, device),
    CONSTRAINT open_counts_opens_positive CHECK (opens > 0),
    CONSTRAINT open_counts_website_length CHECK (char_length(website) <= 253)
);

-- For the job that deletes old rows.
CREATE INDEX open_counts_starts_at_idx ON open_counts (starts_at);
