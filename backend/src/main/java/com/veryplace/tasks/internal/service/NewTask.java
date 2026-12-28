package com.veryplace.tasks.internal.service;

import com.veryplace.tasks.internal.persistence.TaskPriority;
import java.util.List;
import java.util.UUID;

/**
 * A task that is not saved yet.
 *
 * @param description empty when there is nothing more to say
 * @param tagIds tags that are gone are left out
 */
public record NewTask(String title, String description, TaskPriority priority, List<UUID> tagIds) {}
