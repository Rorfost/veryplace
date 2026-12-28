package com.veryplace.tasks.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Deletes tasks for good after their time in the trash. */
@Service
@RequiredArgsConstructor
class TaskTrash {

    private static final String OLD_TASKS = "delete-old-tasks";

    /** For this time, the owner can take a task out of the trash. */
    private static final Duration TIME_IN_THE_TRASH = Duration.ofDays(30);

    private static final int AT_ONCE = 1000;

    private final TaskRepository tasks;
    private final DueWork dueWork;

    @BackgroundJob(OLD_TASKS)
    public void deleteOldTasks() {
        dueWork.run(
                OLD_TASKS,
                tasks.findOldInTheTrash(endOfTheTrash(), AT_ONCE),
                taskId -> tasks.deleteOldInTheTrash(taskId, endOfTheTrash()));
    }

    /** A task that went into the trash before this time is gone for its owner. */
    static Instant endOfTheTrash() {
        return Instant.now().minus(TIME_IN_THE_TRASH);
    }
}
