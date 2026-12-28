package com.veryplace.tasks.internal.web;

import com.veryplace.ownership.PrivateItem;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.service.NewTask;
import com.veryplace.tasks.internal.service.TaskService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class TaskItem implements PrivateItem {

    private final TaskService tasks;

    TaskItem(TaskService tasks) {
        this.tasks = tasks;
    }

    @Override
    public String address() {
        return "/api/v1/tasks/{taskId}";
    }

    @Override
    public String create(UUID ownerId) {
        return "/api/v1/tasks/"
                + tasks.create(ownerId, new NewTask("Pay rent", null, TaskPriority.NONE, null, null, List.of()))
                        .getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/tasks/{taskId}", "{\"done\": true}");
    }
}
