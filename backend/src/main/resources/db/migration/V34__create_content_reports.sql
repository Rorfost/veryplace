-- What people report about shared links, texts, secrets and files. Everybody can do it, also without an account. Never
-- save who did it, such as an account or a network address. Only the email is here, and only when somebody typed it.
CREATE TABLE content_reports (
    id             UUID PRIMARY KEY,
    -- No foreign keys to the item and its owner, because they belong to other modules. A report also stays when the
    -- owner deletes the item.
    shared_item_id UUID NOT NULL,
    -- Empty when somebody without an account shared it.
    item_owner_id  UUID,
    -- What the item is, such as LINK. The list of kinds is only in the code, because it grows with new features.
    item_kind      TEXT NOT NULL,
    -- The link that somebody saw, such as "/s/k7m2xq9r" or "/s/raj/my-trip". Never save what comes after "#", because
    -- it is the key of a secret.
    link           TEXT NOT NULL,
    -- Where a short link went at this moment. The owner can change it later. Empty for every other kind.
    target_url     TEXT,
    reason         TEXT NOT NULL,
    details        TEXT,
    -- Only for our answer. Nobody checked if it belongs to this person.
    reporter_email TEXT,
    created_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT content_reports_item_kind_format CHECK (item_kind ~ '^[A-Z][A-Z_]*$'),
    CONSTRAINT content_reports_link_format CHECK (link ~ '^/s/[a-z0-9_-]{1,50}(/[a-z0-9_-]{1,50})?$'),
    CONSTRAINT content_reports_reason_known CHECK (reason IN ('SPAM', 'PHISHING', 'HARMFUL', 'OTHER')),
    CONSTRAINT content_reports_details_length CHECK (char_length(details) BETWEEN 1 AND 2000),
    CONSTRAINT content_reports_other_needs_details CHECK (reason <> 'OTHER' OR details IS NOT NULL),
    CONSTRAINT content_reports_reporter_email_length CHECK (char_length(reporter_email) BETWEEN 1 AND 254)
);

-- For the job that deletes old rows.
CREATE INDEX content_reports_created_at_idx ON content_reports (created_at);
