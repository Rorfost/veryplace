package com.veryplace.tasks.internal.web;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import com.veryplace.tasks.internal.persistence.Reminder;
import com.veryplace.tasks.internal.persistence.ReminderKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * When the reminder of a task should come.
 *
 * @param at only for CUSTOM, in the time zone of the user
 */
record ReminderRequest(
        @NotNull(message = "must be a kind of reminder") ReminderKind kind,

        @Schema(type = "string", example = "2027-01-31T09:30", nullable = true)
        @JsonFormat(pattern = "uuuu-MM-dd'T'HH:mm", lenient = OptBoolean.FALSE)
        @PossibleDate
        LocalDateTime at) {

    ReminderRequest {
        // The other kinds do not use it.
        at = kind == ReminderKind.CUSTOM ? at : null;
    }

    Reminder toReminder() {
        return new Reminder(kind, at);
    }
}
