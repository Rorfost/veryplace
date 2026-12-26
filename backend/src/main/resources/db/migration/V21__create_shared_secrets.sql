-- The content of a shared item of the kind SECRET. The rules, such as the end date, are in shared_items.
CREATE TABLE shared_secrets (
    shared_item_id UUID PRIMARY KEY REFERENCES shared_items (id) ON DELETE CASCADE,
    -- Only the owner sees it. Empty when the secret has no label.
    label          TEXT,
    -- The browser of the owner locked it, and we never get the key. Empty after somebody opened it, or after its end.
    encrypted_text TEXT,
    -- Empty when nobody opened it.
    opened_at      TIMESTAMPTZ,
    CONSTRAINT shared_secrets_label_length CHECK (char_length(label) BETWEEN 1 AND 100),
    CONSTRAINT shared_secrets_encrypted_text_length CHECK (char_length(encrypted_text) BETWEEN 39 AND 53371),
    -- An opened secret must be gone.
    CONSTRAINT shared_secrets_opened_once CHECK (opened_at IS NULL OR encrypted_text IS NULL)
);
