package com.veryplace.tasks.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.service.NewTask;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * @param description more about the task, as plain text
 * @param priority "NONE" when it is empty
 * @param tagIds tags that are gone are left out
 */
record CreateTaskRequest(
        @NotNull(message = TaskRules.TITLE_MESSAGE) @Size(max = TaskRules.MAX_TITLE, message = TaskRules.TITLE_MESSAGE)
        String title,

        @Size(max = TaskRules.MAX_DESCRIPTION, message = TaskRules.DESCRIPTION_MESSAGE)
        String description,

        TaskPriority priority,

        @Size(max = TaskRules.MAX_TAGS, message = TaskRules.TAGS_MESSAGE)
        List<@NotNull UUID> tagIds) {

    CreateTaskRequest {
        title = UserInput.onOneLine(title);
        description = Description.clean(description);
        priority = priority == null ? TaskPriority.NONE : priority;
        tagIds = tagIds == null ? List.of() : tagIds;
    }

    NewTask toNewTask() {
        return new NewTask(title, description, priority, tagIds);
    }

    /** Leaves out the title and the description, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateTaskRequest[hidden]";
    }
}
