-- Since when we ask the website for its title. Empty when we do not ask.
ALTER TABLE bookmarks ADD COLUMN looking_up_since TIMESTAMPTZ;
