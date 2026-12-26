ALTER TABLE short_links
    -- When we ask again if the website is known as dangerous. Empty when we never got an answer, so the next open asks.
    ADD COLUMN check_again_at TIMESTAMPTZ;
