package com.veryplace.tasks.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.service.TaskChanges;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A field that the request does not have stays the same.
 *
 * @param description {@code null} removes the description
 * @param due {@code null} removes the due date, and a reminder that needs it
 * @param reminder {@code null} removes the reminder. All kinds except CUSTOM need a due date
 * @param done true finishes the task, and false opens it again
 * @param tagIds all tags that the task has from now on
 */
record UpdateTaskRequest(
        @Size(min = 1, max = TaskRules.MAX_TITLE, message = TaskRules.TITLE_MESSAGE)
        String title,

        @Schema(nullable = true)
        Optional<@Size(max = TaskRules.MAX_DESCRIPTION, message = TaskRules.DESCRIPTION_MESSAGE) String> description,

        TaskPriority priority,

        @Schema(nullable = true) Optional<@Valid DueDate> due,

        @Schema(nullable = true) Optional<@Valid ReminderRequest> reminder,

        Boolean done,

        @Size(max = TaskRules.MAX_TAGS, message = TaskRules.TAGS_MESSAGE)
        List<@NotNull UUID> tagIds) {

    UpdateTaskRequest {
        // An empty title must give an error, and not look like a title that stays the same.
        title = title == null ? null : Objects.requireNonNullElse(UserInput.onOneLine(title), "");
        description = description == null ? null : description.map(UserInput::onManyLines);
    }

    TaskChanges toChanges() {
        return new TaskChanges(
                title,
                description,
                priority,
                due == null ? null : due.map(DueDate::toDue),
                reminder == null ? null : reminder.map(ReminderRequest::toReminder),
                done,
                tagIds);
    }

    /** Leaves out the title and the description, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateTaskRequest[hidden]";
    }
}
