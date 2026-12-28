package com.veryplace.tasks.internal.service;

import com.veryplace.tasks.internal.persistence.TaskEntity;
import java.util.List;
import java.util.UUID;

/**
 * One page of the tasks of a user.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record TaskPage(List<TaskEntity> tasks, UUID nextCursor) {}
