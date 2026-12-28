-- What users chose in their settings, one column for each setting. An empty column means that there is no choice yet.
-- An account gets its row with the first change.
CREATE TABLE account_settings (
    account_id UUID PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    -- Without a choice, the pages use the theme of the device.
    theme      TEXT,
    CONSTRAINT account_settings_theme_known CHECK (theme IN ('light', 'dark'))
);
