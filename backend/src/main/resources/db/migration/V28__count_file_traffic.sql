-- How much content of whose files we moved on each day. Our storage service allows only some traffic in one month.
CREATE TABLE file_traffic (
    day        DATE NOT NULL,
    -- The owner of the files, also when a visitor downloads one. No foreign key, because accounts belongs to another
    -- module. A job deletes old rows.
    account_id UUID NOT NULL,
    used_by    TEXT NOT NULL,
    bytes      BIGINT NOT NULL,
    PRIMARY KEY (day, account_id, used_by),
    CONSTRAINT file_traffic_used_by_known CHECK (used_by IN ('OWNER', 'VISITORS')),
    CONSTRAINT file_traffic_bytes_positive CHECK (bytes > 0)
);
