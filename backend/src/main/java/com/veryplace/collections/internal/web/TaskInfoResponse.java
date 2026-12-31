package com.veryplace.collections.internal.web;

import com.veryplace.collections.Thing;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;

/** @param dueTime such as "09:30". Empty when the whole day counts */
record TaskInfoResponse(
        boolean isDone,
        @Schema(nullable = true) LocalDate dueDate,
        @Schema(nullable = true, type = "string") LocalTime dueTime) {

    static TaskInfoResponse from(Thing.TaskInfo task) {
        return task == null ? null : new TaskInfoResponse(task.isDone(), task.dueDate(), task.dueTime());
    }
}
