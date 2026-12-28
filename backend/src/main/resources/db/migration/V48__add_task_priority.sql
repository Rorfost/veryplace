-- NONE means that the user did not choose a priority.
ALTER TABLE tasks
    ADD COLUMN priority TEXT NOT NULL DEFAULT 'NONE',
    ADD CONSTRAINT tasks_priority CHECK (priority IN ('NONE', 'LOW', 'MEDIUM', 'HIGH'));
