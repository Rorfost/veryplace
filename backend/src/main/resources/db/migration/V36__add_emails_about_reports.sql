-- When the team got an email about it, or when the admin decided about the report. Empty until then.
ALTER TABLE feedback ADD COLUMN team_told_at TIMESTAMPTZ;

ALTER TABLE content_reports
    ADD COLUMN team_told_at TIMESTAMPTZ,
    -- When the person got an email with our decision. It stays empty when there is no email address.
    ADD COLUMN answered_at TIMESTAMPTZ;

-- For the jobs that send these emails. They look often, and most of the time there is nothing to do.
CREATE INDEX feedback_untold_idx ON feedback (id) WHERE team_told_at IS NULL;
CREATE INDEX content_reports_untold_idx ON content_reports (id) WHERE team_told_at IS NULL;
CREATE INDEX content_reports_unanswered_idx ON content_reports (id)
    WHERE reporter_email IS NOT NULL AND answered_at IS NULL;
