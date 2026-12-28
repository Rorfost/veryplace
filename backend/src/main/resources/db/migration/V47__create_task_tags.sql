-- Which task has which tag. Also for tasks in the trash, so a restored task has its tags again.
CREATE TABLE task_tags (
    task_id UUID NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
    -- No foreign key, because tags belongs to another module. It tells us when a tag is deleted.
    tag_id  UUID NOT NULL,
    PRIMARY KEY (task_id, tag_id)
);

-- For the tasks with a tag.
CREATE INDEX task_tags_tag_idx ON task_tags (tag_id);
