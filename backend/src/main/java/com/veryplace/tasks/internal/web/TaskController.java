package com.veryplace.tasks.internal.web;

import com.veryplace.access.AccessService;
import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskFilter;
import com.veryplace.tasks.internal.persistence.TaskPriority;
import com.veryplace.tasks.internal.persistence.TaskSort;
import com.veryplace.tasks.internal.persistence.TaskView;
import com.veryplace.tasks.internal.service.InvalidReminderException;
import com.veryplace.tasks.internal.service.TaskLimits;
import com.veryplace.tasks.internal.service.TaskNotFoundException;
import com.veryplace.tasks.internal.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
class TaskController {

    private final TaskService tasks;
    private final TaskLimits limits;
    private final AccessService access;

    @Operation(
            summary = "Create a task",
            description =
                    "Only the title is required. A task is private: only its owner can read it. With a collection, the task"
                            + " goes into it at once and belongs to its owner. Then tags and a reminder of somebody else are"
                            + " left out.")
    @ApiErrors({
        InvalidReminderException.class,
        CollectionNotFoundException.class,
        CollectionFullException.class,
        RightTooLowException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TaskResponse createTask(
            @AuthenticationPrincipal UUID accountId,
            @RequestParam(required = false) UUID collectionId,
            @Valid @RequestBody CreateTaskRequest request) {

        limits.checkNew(accountId);

        return describe(accountId, tasks.create(accountId, request.toNewTask(), collectionId));
    }

    @Operation(
            summary = "Show my tasks",
            description =
                    "The task that is due first comes first, and tasks without a date come last. In the list of done tasks,"
                            + " the one that was done last always comes first. SOON has everything late and"
                            + " the next 7 days. OVERDUE, TODAY, UPCOMING and SOON look at the"
                            + " day in the time zone of the user. Tasks in the trash are not in the list.")
    @GetMapping
    TasksResponse showMyTasks(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "Which tasks to show.") @RequestParam(defaultValue = "OPEN") TaskView view,
            @Parameter(description = "Only the tasks with this priority.") @RequestParam(required = false)
                    TaskPriority priority,
            @Parameter(description = "Only the tasks with this tag.") @RequestParam(required = false) UUID tagId,
            @Parameter(description = "The order of open tasks.") @RequestParam(defaultValue = "DUE_DATE") TaskSort sort,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        var filter = new TaskFilter(view, priority, tagId);

        return TasksResponse.from(tasks.findPage(accountId, filter, sort, cursor));
    }

    @Operation(summary = "Show a task", description = "Mine, or one in a collection that somebody shared with me.")
    @ApiErrors(TaskNotFoundException.class)
    @GetMapping("/{taskId}")
    TaskResponse showTask(@AuthenticationPrincipal UUID accountId, @PathVariable UUID taskId) {
        return describe(accountId, tasks.find(accountId, taskId));
    }

    @Operation(
            summary = "Change, finish or reopen a task",
            description =
                    "A field that the request does not have stays the same. The tags replace all tags of the task, and"
                            + " tags that are gone are left out. Somebody with the right to edit can change everything"
                            + " except the tags and the reminder.")
    @ApiErrors({
        TaskNotFoundException.class,
        RightTooLowException.class,
        InvalidReminderException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{taskId}")
    TaskResponse updateTask(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequest request) {
        limits.checkChange(accountId);

        return describe(accountId, tasks.update(accountId, taskId, request.toChanges()));
    }

    private TaskResponse describe(UUID accountId, TaskEntity task) {
        return TaskResponse.from(task, access.describe(accountId, task));
    }

    @Operation(
            summary = "Delete a task",
            description = "The task goes to the trash. The owner can restore it for 30 days.")
    @ApiErrors(TaskNotFoundException.class)
    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTask(@AuthenticationPrincipal UUID accountId, @PathVariable UUID taskId) {
        tasks.moveToTrash(accountId, taskId);
    }

    @Operation(
            summary = "Restore a deleted task",
            description =
                    "Works for 30 days after the task was deleted. A task that is not in the trash stays the same.")
    @ApiErrors({TaskNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/{taskId}/restore")
    TaskResponse restoreTask(@AuthenticationPrincipal UUID accountId, @PathVariable UUID taskId) {
        limits.checkChange(accountId);

        return TaskResponse.from(tasks.restore(accountId, taskId));
    }
}
