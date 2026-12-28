-- Finds every shared file with the same content, so a blocked file cannot come back as a copy.
CREATE INDEX files_shared_sha256_idx ON files (sha256) WHERE shared_item_id IS NOT NULL;
