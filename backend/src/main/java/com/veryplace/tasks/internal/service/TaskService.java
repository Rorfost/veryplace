package com.veryplace.tasks.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.account.AccountService;
import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.tags.UserTags;
import com.veryplace.tasks.internal.persistence.Due;
import com.veryplace.tasks.internal.persistence.Reminder;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskFilter;
import com.veryplace.tasks.internal.persistence.TaskList;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import com.veryplace.tasks.internal.persistence.TaskSort;
import com.veryplace.trash.TrashTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskService {

    /** With one more than a page has, we know if there is a next page. */
    private static final int ONE_MORE = TaskList.PAGE_SIZE + 1;

    private final TaskRepository tasks;
    private final TaskList list;
    private final UserTags tags;
    private final AccountService accounts;
    private final AccessService access;
    private final NewThings newThings;

    /**
     * The new task belongs to the owner of the collection.
     *
     * @param collectionId a collection that gets it at once. {@code null} for none
     */
    @Transactional
    public TaskEntity create(UUID accountId, NewTask newTask, UUID collectionId) {
        UUID ownerId = newThings.findOwner(accountId, collectionId);
        boolean isOwner = accountId.equals(ownerId);
        // The owner does not have the tags of somebody else, so they are left out.
        Set<UUID> tagIds = tags.findAndLock(ownerId, newTask.tagIds());

        var task = new TaskEntity(ownerId, newTask.title());
        task.describe(newTask.description());
        task.prioritize(newTask.priority());
        // Only the owner gets the reminder, so nobody else can choose it.
        schedule(task, newTask.due(), isOwner ? newTask.reminder() : null);
        task.changeTags(tagIds);

        TaskEntity saved = tasks.save(task);
        newThings.add(accountId, collectionId, ThingKind.TASK, saved.getId());

        return saved;
    }

    /** @param cursor the last task of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public TaskPage findPage(UUID accountId, TaskFilter filter, TaskSort sort, UUID cursor) {
        LocalDate today = LocalDate.now(accounts.findTimeZone(accountId));
        List<TaskEntity> found = list.find(accountId, today, filter, sort, cursor, ONE_MORE);

        List<TaskEntity> page = found.stream().limit(TaskList.PAGE_SIZE).toList();
        UUID nextCursor = found.size() == ONE_MORE ? page.getLast().getId() : null;

        return new TaskPage(page, nextCursor);
    }

    @Transactional(readOnly = true)
    public TaskEntity find(UUID accountId, UUID taskId) {
        return access.open(accountId, tasks.findOfAnybody(taskId), Right.VIEW).orElseThrow(TaskNotFoundException::new);
    }

    @Transactional
    public TaskEntity update(UUID accountId, UUID taskId, TaskChanges changes) {
        // The tags come before the task, like when somebody deletes a tag.
        // The other way round, two changes could wait for each other forever.
        Set<UUID> tagIds = changes.tagIds() == null ? null : tags.findAndLock(accountId, changes.tagIds());

        TaskEntity task = access.open(accountId, tasks.findAndLockOfAnybody(taskId), rightFor(changes))
                .orElseThrow(TaskNotFoundException::new);

        if (changes.title() != null) {
            task.rename(changes.title());
        }

        if (changes.description() != null) {
            task.describe(changes.description().orElse(null));
        }

        if (changes.priority() != null) {
            task.prioritize(changes.priority());
        }

        if (changes.due() != null || changes.reminder() != null) {
            reschedule(task, changes);
        }

        if (tagIds != null) {
            task.changeTags(tagIds);
        }

        if (changes.done() != null) {
            finishOrReopen(task, changes.done());
        }

        return task;
    }

    /** The tags are only for the owner, and only the owner gets the reminder. */
    private static Right rightFor(TaskChanges changes) {
        return changes.tagIds() == null && changes.reminder() == null ? Right.EDIT : Right.OWNER;
    }

    private void reschedule(TaskEntity task, TaskChanges changes) {
        Due due = changes.due() == null ? task.getDue() : changes.due().orElse(null);

        if (changes.reminder() != null) {
            schedule(task, due, changes.reminder().orElse(null));
        } else if (due == null
                && task.getReminder() != null
                && task.getReminder().needsDueDate()) {
            // The user only removed the due date, so the reminder has nothing to wait for anymore.
            schedule(task, null, null);
        } else {
            schedule(task, due, task.getReminder());
        }
    }

    private void schedule(TaskEntity task, Due due, Reminder reminder) {
        if (reminder != null && !canCome(reminder, due)) {
            throw new InvalidReminderException();
        }

        task.schedule(due, reminder, accounts.findTimeZone(task.getAccountId()));
    }

    private static boolean canCome(Reminder reminder, Due due) {
        return reminder.needsDueDate() ? due != null : reminder.at() != null;
    }

    private static void finishOrReopen(TaskEntity task, boolean done) {
        if (done) {
            task.finish();
        } else {
            task.reopen();
        }
    }

    @Transactional
    public void moveToTrash(UUID accountId, UUID taskId) {
        findAndLock(accountId, taskId).moveToTrash();
    }

    /** A task that is not in the trash stays as it is, so the browser can safely ask two times. */
    @Transactional
    public TaskEntity restore(UUID accountId, UUID taskId) {
        tasks.takeOutOfTrash(taskId, accountId, TrashTime.oldestDeletion());

        return findAndLock(accountId, taskId);
    }

    /** Two changes at the same moment must wait for each other. Otherwise a change could undo the deletion. */
    private TaskEntity findAndLock(UUID accountId, UUID taskId) {
        return tasks.findAndLockByIdAndAccountId(taskId, accountId).orElseThrow(TaskNotFoundException::new);
    }
}
