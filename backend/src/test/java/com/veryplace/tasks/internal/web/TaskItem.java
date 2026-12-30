package com.veryplace.tasks.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.service.NewTask;
import com.veryplace.tasks.internal.service.TaskService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class TaskItem implements SharedPrivateItem {

    private final TaskService tasks;
    private final JdbcClient jdbc;

    TaskItem(TaskService tasks, JdbcClient jdbc) {
        this.tasks = tasks;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/tasks/{taskId}";
    }

    @Override
    public String create(UUID ownerId) {
        return "/api/v1/tasks/"
                + tasks.create(ownerId, new NewTask("Pay rent", null, TaskPriority.NONE, null, null, List.of()), null)
                        .getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/tasks/{taskId}", "{\"done\": true}");
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/tasks/{taskId}", Right.VIEW,
                "PATCH /api/v1/tasks/{taskId}", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(
                AccessKind.COLLECTION,
                TestCollections.insertWith(jdbc, ownerId, ThingKind.TASK, SharedPrivateItem.lastIdOf(address)));
    }
}
