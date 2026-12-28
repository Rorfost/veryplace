package com.veryplace.tasks.internal.persistence;

import java.util.UUID;

/**
 * Which tasks a list shows. An empty part does not matter, except for the view.
 *
 * @param tagId only the tasks with this tag
 */
public record TaskFilter(TaskView view, UUID tagId) {}
