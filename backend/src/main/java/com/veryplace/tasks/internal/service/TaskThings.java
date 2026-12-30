package com.veryplace.tasks.internal.service;

import com.veryplace.collections.NewThing;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.Thing.TaskInfo;
import com.veryplace.collections.ThingKind;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Open and done tasks for a collection. */
@Component
class TaskThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, title AS name, left(description, %d) AS text, description, NULL AS url, done_at, due_on,
                due_time
            FROM tasks
            WHERE deleted_at IS NULL
            """.formatted(TEXT_LENGTH);

    /** Without the tags and the reminder, because they are only for the person who made the task. */
    private static final String COPY = """
            INSERT INTO tasks (account_id, title, description, done_at, priority, due_on, due_time)
            SELECT :ownerId, title, description, done_at, priority, due_on, due_time FROM tasks
            WHERE id = :thingId AND account_id = :accountId AND deleted_at IS NULL
            RETURNING id
            """;

    private final JdbcClient jdbc;
    private final TaskRepository tasks;

    TaskThings(JdbcClient jdbc, TaskRepository tasks) {
        super(jdbc, ThingKind.TASK, "tasks", THINGS);
        this.jdbc = jdbc;
        this.tasks = tasks;
    }

    @Override
    @Transactional
    public void copy(UUID accountId, UUID taskId, UUID ownerId, Consumer<UUID> afterCopy) {
        copyRow(COPY, accountId, taskId, ownerId, afterCopy);
    }

    /** Open and without a date, because the plan of somebody else is not the plan of the person who saves it. */
    @Override
    public Map<UUID, UUID> save(UUID ownerId, Collection<UUID> taskIds, UUID accountId) {
        return saveRows("title, description", ownerId, taskIds, accountId);
    }

    @Override
    public UUID make(UUID accountId, NewThing task) {
        return jdbc.sql("INSERT INTO tasks (account_id, title, description) VALUES (?, ?, ?) RETURNING id")
                .params(accountId, task.title(), task.text())
                .query(UUID.class)
                .single();
    }

    /** With the whole text, because a visitor has no other page for it. Never the priority or the tags. */
    @Override
    public List<Thing> findForVisitors(UUID ownerId, Collection<UUID> taskIds) {
        return find(ownerId, taskIds, (row, _) -> {
            Thing task = toThing(row);

            return new Thing(
                    task.kind(), task.id(), task.name(), row.getString("description"), null, null, task.task());
        });
    }

    @Override
    @Transactional
    public void finish(UUID ownerId, UUID taskId, boolean isDone) {
        tasks.findAndLockByIdAndAccountId(taskId, ownerId).ifPresent(task -> {
            if (isDone) {
                task.finish();
            } else {
                task.reopen();
            }
        });
    }

    @Override
    protected Thing toThing(ResultSet row) throws SQLException {
        TaskInfo task = new TaskInfo(
                row.getTimestamp("done_at") != null,
                row.getObject("due_on", LocalDate.class),
                row.getObject("due_time", LocalTime.class));

        return toThing(row, null, task);
    }
}
