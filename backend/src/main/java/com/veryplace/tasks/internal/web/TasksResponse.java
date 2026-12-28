package com.veryplace.tasks.internal.web;

import com.veryplace.tasks.internal.service.TaskPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record TasksResponse(
        List<TaskResponse> items, @Schema(nullable = true) UUID nextCursor) {

    static TasksResponse from(TaskPage page) {
        return new TasksResponse(page.tasks().stream().map(TaskResponse::from).toList(), page.nextCursor());
    }
}
