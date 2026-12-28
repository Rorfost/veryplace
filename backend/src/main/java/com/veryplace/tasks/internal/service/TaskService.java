package com.veryplace.tasks.internal.service;

import com.veryplace.tags.UserTags;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskFilter;
import com.veryplace.tasks.internal.persistence.TaskList;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import com.veryplace.tasks.internal.persistence.TaskSort;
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

    @Transactional
    public TaskEntity create(UUID accountId, NewTask newTask) {
        Set<UUID> tagIds = tags.findAndLock(accountId, newTask.tagIds());

        var task = new TaskEntity(accountId, newTask.title());
        task.describe(newTask.description());
        task.prioritize(newTask.priority());
        task.changeTags(tagIds);

        return tasks.save(task);
    }

    /** @param cursor the last task of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public TaskPage findPage(UUID accountId, TaskFilter filter, TaskSort sort, UUID cursor) {
        List<TaskEntity> found = list.find(accountId, filter, sort, cursor, ONE_MORE);

        List<TaskEntity> page = found.stream().limit(TaskList.PAGE_SIZE).toList();
        UUID nextCursor = found.size() == ONE_MORE ? page.getLast().getId() : null;

        return new TaskPage(page, nextCursor);
    }

    @Transactional(readOnly = true)
    public TaskEntity find(UUID accountId, UUID taskId) {
        return tasks.findByIdAndAccountId(taskId, accountId).orElseThrow(TaskNotFoundException::new);
    }

    @Transactional
    public TaskEntity update(UUID accountId, UUID taskId, TaskChanges changes) {
        // The tags come before the task, like when somebody deletes a tag.
        // The other way round, two changes could wait for each other forever.
        Set<UUID> tagIds = changes.tagIds() == null ? null : tags.findAndLock(accountId, changes.tagIds());

        TaskEntity task = findAndLock(accountId, taskId);

        if (changes.title() != null) {
            task.rename(changes.title());
        }

        if (changes.description() != null) {
            task.describe(changes.description().orElse(null));
        }

        if (changes.priority() != null) {
            task.prioritize(changes.priority());
        }

        if (tagIds != null) {
            task.changeTags(tagIds);
        }

        if (changes.done() != null) {
            finishOrReopen(task, changes.done());
        }

        return task;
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
        tasks.takeOutOfTrash(taskId, accountId, TaskTrash.endOfTheTrash());

        return find(accountId, taskId);
    }

    /** Two changes at the same moment must wait for each other. Otherwise a change could undo the deletion. */
    private TaskEntity findAndLock(UUID accountId, UUID taskId) {
        return tasks.findAndLockByIdAndAccountId(taskId, accountId).orElseThrow(TaskNotFoundException::new);
    }
}
