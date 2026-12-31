-- Visitors can report a public profile too. Such a case has the account in thing_id, and also the address that the person
-- saw, such as "/u/raj".
ALTER TABLE report_cases
    DROP CONSTRAINT report_cases_link_or_thing,
    DROP CONSTRAINT report_cases_link_format,
    ADD CONSTRAINT report_cases_link_or_thing CHECK (
        num_nonnulls(shared_item_id, thing_id) = 1
        AND (link IS NULL) = (thing_id IS NOT NULL AND item_kind <> 'PROFILE')
        AND (thing_link_id IS NULL OR thing_id IS NOT NULL)),
    ADD CONSTRAINT report_cases_link_format
        CHECK (link ~ '^(/s/[a-z0-9_-]{1,50}(/[a-z0-9_-]{1,50})?|/u/[a-z0-9_]{1,30})$');

ALTER TABLE content_reports
    DROP CONSTRAINT content_reports_link_format,
    ADD CONSTRAINT content_reports_link_format
        CHECK (link ~ '^(/s/[a-z0-9_-]{1,50}(/[a-z0-9_-]{1,50})?|/u/[a-z0-9_]{1,30})$');
