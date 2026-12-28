package com.veryplace.tasks.internal.web;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import com.veryplace.tasks.internal.persistence.Due;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Until when a task should be done, in the time zone of the user.
 *
 * @param time empty when the whole day is fine. Strict, because "24:00" would become 0:00 of the same day
 */
record DueDate(
        @NotNull(message = "must be a date, such as 2027-01-31") @PossibleDate
        LocalDate date,

        @Schema(type = "string", example = "09:30", nullable = true)
        @JsonFormat(pattern = "HH:mm", lenient = OptBoolean.FALSE)
        LocalTime time) {

    static DueDate from(Due due) {
        return due == null ? null : new DueDate(due.date(), due.time());
    }

    Due toDue() {
        return new Due(date, time);
    }
}
