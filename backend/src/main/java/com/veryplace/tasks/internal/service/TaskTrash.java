package com.veryplace.tasks.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted tasks. Deletes them for good after their time in the trash. */
@Service
class TaskTrash extends TableTrash {

    private static final String OLD_TASKS = "delete-old-tasks";

    private static final int AT_ONCE = 1000;

    private final TaskRepository tasks;
    private final DueWork dueWork;

    TaskTrash(
            JdbcClient jdbc,
            ApplicationEventPublisher events,
            TransactionOperations transactions,
            TaskRepository tasks,
            DueWork dueWork) {

        super(jdbc, events, transactions, TrashKind.TASK, "tasks", "title");
        this.tasks = tasks;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_TASKS)
    public void deleteOldTasks() {
        dueWork.run(OLD_TASKS, tasks.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE), this::deleteAfterItsTime);
    }
}
