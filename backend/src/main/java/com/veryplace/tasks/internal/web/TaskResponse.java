package com.veryplace.tasks.internal.web;

import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A task of the user who is logged in.
 *
 * @param description plain text. Empty when there is nothing more to say
 * @param doneAt empty while the task is open
 */
record TaskResponse(
        UUID id,
        String title,
        @Schema(nullable = true) String description,
        TaskPriority priority,
        @Schema(nullable = true) DueDate due,
        @Schema(nullable = true) ReminderResponse reminder,
        List<UUID> tagIds,
        @Schema(nullable = true) Instant doneAt,
        Instant createdAt) {

    static TaskResponse from(TaskEntity task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                DueDate.from(task.getDue()),
                ReminderResponse.from(task),
                List.copyOf(task.getTagIds()),
                task.getDoneAt(),
                task.getCreatedAt());
    }
}
