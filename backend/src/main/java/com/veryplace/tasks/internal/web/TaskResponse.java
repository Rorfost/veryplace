package com.veryplace.tasks.internal.web;

import com.veryplace.access.MyAccess;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A task of the user who is logged in, or one that somebody shared.
 *
 * @param access what the user may do with it. Only the owner sees the reminder and the tags
 * @param description plain text. Empty when there is nothing more to say
 * @param doneAt empty while the task is open
 */
record TaskResponse(
        UUID id,
        MyAccess access,
        String title,
        @Schema(nullable = true) String description,
        TaskPriority priority,
        @Schema(nullable = true) DueDate due,
        @Schema(nullable = true) ReminderResponse reminder,
        List<UUID> tagIds,
        @Schema(nullable = true) Instant doneAt,
        Instant createdAt) {

    /** For an own task. */
    static TaskResponse from(TaskEntity task) {
        return from(task, MyAccess.TO_AN_OWN_THING);
    }

    static TaskResponse from(TaskEntity task, MyAccess access) {
        return new TaskResponse(
                task.getId(),
                access,
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                DueDate.from(task.getDue()),
                access.isToAnOwnThing() ? ReminderResponse.from(task) : null,
                access.isToAnOwnThing() ? List.copyOf(task.getTagIds()) : List.of(),
                task.getDoneAt(),
                task.getCreatedAt());
    }
}
