package com.veryplace.tasks.internal.persistence;

import java.util.UUID;

/**
 * Which tasks a list shows. An empty part does not matter, except for the view.
 *
 * @param priority only the tasks with this priority
 * @param tagId only the tasks with this tag
 */
public record TaskFilter(TaskView view, TaskPriority priority, UUID tagId) {}
