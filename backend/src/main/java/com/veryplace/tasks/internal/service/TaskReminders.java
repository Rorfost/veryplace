package com.veryplace.tasks.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import com.veryplace.tasks.internal.persistence.Due;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

/** Sends the reminders of tasks at the moment that the user chose. */
@Component
@RequiredArgsConstructor
class TaskReminders {

    private static final String JOB = "send-task-reminders";

    /** After this time, a reminder confuses more than it helps. The task still shows as overdue. */
    private static final Duration TOO_LATE = Duration.ofHours(12);

    private static final int USERS_AT_ONCE = 500;

    /** Somebody with more than this gets the rest in the next email, one minute later. */
    private static final Limit TASKS_IN_ONE_EMAIL = Limit.of(50);

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.UK);

    private final TaskRepository tasks;
    private final Notifications notifications;
    private final DueWork dueWork;

    /** Goes through the users and not through the tasks, so everything for one user is in one email. */
    @BackgroundJob(value = JOB, everyMinutes = 1)
    void sendReminders() {
        Instant now = Instant.now();
        tasks.dropRemindersBefore(now.minus(TOO_LATE));

        dueWork.run(JOB, tasks.findUsersToRemind(now, USERS_AT_ONCE), this::remind);
    }

    private void remind(UUID accountId) {
        List<TaskEntity> due = tasks.findAllToRemind(accountId, Instant.now(), TASKS_IN_ONE_EMAIL);

        // Another copy of the backend was faster.
        if (due.isEmpty()) {
            return;
        }

        var notification = new Notification(
                accountId,
                NotificationKind.TASK_REMINDER,
                due.stream().map(TaskReminders::toItem).toList());

        // When the user got enough emails for today, the reminders stay due.
        if (notifications.send(notification)) {
            due.forEach(task -> tasks.markReminderAsSent(task.getId(), task.getRemindAt()));
        }
    }

    /** Only the title. The description stays private, because our email account keeps a copy of every email. */
    private static Notification.Item toItem(TaskEntity task) {
        return new Notification.Item(task.getId(), task.getRemindAt(), task.getTitle(), describe(task.getDue()));
    }

    private static String describe(Due due) {
        if (due == null) {
            return null;
        }

        String day = "due on " + DATE.format(due.date());

        return due.time() == null ? day : day + " at " + TIME.format(due.time());
    }
}
