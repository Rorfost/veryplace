-- All reports about one shared item belong to one case. So the admin looks at it and decides only one time, also when 30
-- people report the same link.
CREATE TABLE report_cases (
    id             UUID PRIMARY KEY,
    -- No foreign keys to the item and its owner, because they belong to other modules. A case also stays when the owner
    -- deletes the item.
    shared_item_id UUID NOT NULL,
    -- Empty when somebody without an account shared it.
    item_owner_id  UUID,
    -- What the item is, such as LINK. The list of kinds is only in the code, because it grows with new features.
    item_kind      TEXT NOT NULL,
    -- The link in the newest report.
    link           TEXT NOT NULL,
    status         TEXT NOT NULL,
    last_report_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT report_cases_shared_item_id_unique UNIQUE (shared_item_id),
    CONSTRAINT report_cases_item_kind_format CHECK (item_kind ~ '^[A-Z][A-Z_]*$'),
    CONSTRAINT report_cases_link_format CHECK (link ~ '^/s/[a-z0-9_-]{1,50}(/[a-z0-9_-]{1,50})?$'),
    CONSTRAINT report_cases_status_known CHECK (status IN ('NEW', 'IN_PROGRESS', 'RESOLVED'))
);

-- For the list of the admin.
CREATE INDEX report_cases_status_idx ON report_cases (status, last_report_at, id);

-- Everything that the admin decided. A case can have more than one, for example after a mistake or after a new report.
CREATE TABLE report_decisions (
    id           UUID PRIMARY KEY,
    case_id      UUID NOT NULL REFERENCES report_cases (id) ON DELETE CASCADE,
    decision     TEXT NOT NULL,
    -- Only when the admin turned the item off.
    block_reason TEXT,
    -- No foreign key, because accounts belong to another module.
    admin_id     UUID NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT report_decisions_decision_known
        CHECK (decision IN ('TURNED_OFF', 'NOTHING_WRONG', 'TURNED_ON', 'ITEM_GONE')),
    CONSTRAINT report_decisions_block_reason_known CHECK (block_reason IN ('SPAM', 'PHISHING', 'HARMFUL')),
    CONSTRAINT report_decisions_reason_only_for_turned_off
        CHECK ((decision = 'TURNED_OFF') = (block_reason IS NOT NULL))
);

CREATE INDEX report_decisions_case_id_idx ON report_decisions (case_id);

-- Reports that are already here get a case too.
INSERT INTO report_cases (id, shared_item_id, item_owner_id, item_kind, link, status, last_report_at)
SELECT DISTINCT ON (shared_item_id)
    uuidv7(), shared_item_id, item_owner_id, item_kind, link, 'NEW', created_at
FROM content_reports
ORDER BY shared_item_id, created_at DESC;

ALTER TABLE content_reports ADD COLUMN case_id UUID REFERENCES report_cases (id) ON DELETE CASCADE;

UPDATE content_reports r SET case_id = c.id FROM report_cases c WHERE c.shared_item_id = r.shared_item_id;

-- The case knows the item now.
ALTER TABLE content_reports
    ALTER COLUMN case_id SET NOT NULL,
    DROP COLUMN shared_item_id,
    DROP COLUMN item_owner_id,
    DROP COLUMN item_kind;

CREATE INDEX content_reports_case_id_idx ON content_reports (case_id, id);

-- The admin works through the messages of users in the same way.
ALTER TABLE feedback
    ADD COLUMN status TEXT NOT NULL DEFAULT 'NEW',
    ADD CONSTRAINT feedback_status_known CHECK (status IN ('NEW', 'IN_PROGRESS', 'RESOLVED'));

CREATE INDEX feedback_status_idx ON feedback (status, id);
