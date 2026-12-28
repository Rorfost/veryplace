package com.veryplace.tasks.internal.service;

import com.veryplace.tasks.internal.persistence.TaskPriority;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What changes in a task. {@code null} changes nothing.
 *
 * @param description an empty one removes the description
 * @param done false opens the task again
 * @param tagIds all tags that the task has from now on. Tags that are gone are left out
 */
public record TaskChanges(
        String title, Optional<String> description, TaskPriority priority, Boolean done, List<UUID> tagIds) {}
