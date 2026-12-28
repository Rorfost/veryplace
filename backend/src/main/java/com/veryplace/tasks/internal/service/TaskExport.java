package com.veryplace.tasks.internal.service;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.tags.TagNames;
import com.veryplace.tags.UserTags;
import com.veryplace.tasks.internal.persistence.Due;
import com.veryplace.tasks.internal.persistence.Reminder;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class TaskExport implements ExportPart {

    private static final Limit AT_ONCE = Limit.of(200);

    private final TaskRepository tasks;
    private final UserTags tags;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        TagNames tagNames = tags.findNames(accountId);

        files.addJsonList(
                "tasks",
                ExportPages.read(after -> tasks.findAfter(accountId, after, AT_ONCE), TaskEntity::getId)
                        .map(task -> ExportedTask.from(task, tagNames)));
    }

    /**
     * @param due in the time zone of the user
     * @param doneAt missing while the task is open
     */
    private record ExportedTask(
            String title,
            String description,
            TaskPriority priority,
            Due due,
            Reminder reminder,
            List<String> tags,
            Instant doneAt,
            Instant createdAt) {

        static ExportedTask from(TaskEntity task, TagNames tagNames) {
            return new ExportedTask(
                    task.getTitle(),
                    task.getDescription(),
                    task.getPriority(),
                    task.getDue(),
                    task.getReminder(),
                    tagNames.of(task.getTagIds()),
                    task.getDoneAt(),
                    task.getCreatedAt());
        }
    }
}
