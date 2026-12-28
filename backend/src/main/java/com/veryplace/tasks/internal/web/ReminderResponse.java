package com.veryplace.tasks.internal.web;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.veryplace.tasks.internal.persistence.ReminderKind;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * The reminder of a task.
 *
 * @param at what the user chose for CUSTOM, in the time zone of the user
 * @param comesAt the exact moment. Empty when no reminder will come, because it is sent already or its time is over
 */
record ReminderResponse(
        ReminderKind kind,

        @Schema(type = "string", example = "2027-01-31T09:30", nullable = true)
        @JsonFormat(pattern = "uuuu-MM-dd'T'HH:mm")
        LocalDateTime at,

        @Schema(nullable = true) Instant comesAt) {

    static ReminderResponse from(TaskEntity task) {
        var reminder = task.getReminder();

        return reminder == null ? null : new ReminderResponse(reminder.kind(), reminder.at(), task.getRemindAt());
    }
}
