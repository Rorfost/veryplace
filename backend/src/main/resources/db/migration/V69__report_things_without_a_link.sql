-- Somebody with access can report a thing that has no public link, such as a note that only three people can open. Such a
-- case knows the thing and not the link.
ALTER TABLE report_cases
    ADD COLUMN thing_id UUID,
    -- The link that we blocked to stop the thing. It stays blocked also after the thing is gone.
    ADD COLUMN thing_link_id UUID,
    ALTER COLUMN shared_item_id DROP NOT NULL,
    ALTER COLUMN link DROP NOT NULL,
    ADD CONSTRAINT report_cases_link_or_thing CHECK (
        num_nonnulls(shared_item_id, thing_id) = 1
        AND (link IS NULL) = (shared_item_id IS NULL)
        AND (thing_link_id IS NULL OR thing_id IS NOT NULL)),
    ADD CONSTRAINT report_cases_thing_unique UNIQUE (item_kind, thing_id);

ALTER TABLE content_reports ALTER COLUMN link DROP NOT NULL;
