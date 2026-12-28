-- The screenshots that users add to their feedback. The picture itself is in the storage service, under storage_key.
--
-- A screenshot belongs to a message only through feedback.screenshot_id. A screenshot that no message uses is old, so a
-- job deletes it. This is also true when its message is gone.
CREATE TABLE feedback_screenshots (
    id          UUID PRIMARY KEY,
    -- Our own random name for the picture, never an address of the storage service.
    storage_key TEXT NOT NULL,
    size_bytes  INTEGER NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT feedback_screenshots_storage_key_unique UNIQUE (storage_key),
    CONSTRAINT feedback_screenshots_storage_key_format CHECK (storage_key ~ '^[0-9a-f]{32}$'),
    CONSTRAINT feedback_screenshots_size CHECK (size_bytes BETWEEN 1 AND 10485760)
);

-- For the job that deletes old screenshots.
CREATE INDEX feedback_screenshots_created_at_idx ON feedback_screenshots (created_at);

ALTER TABLE feedback
    -- Empty without a screenshot, and after it was deleted. We keep it for a shorter time than the message.
    ADD COLUMN screenshot_id UUID REFERENCES feedback_screenshots (id) ON DELETE SET NULL,
    ADD CONSTRAINT feedback_screenshot_id_unique UNIQUE (screenshot_id);
