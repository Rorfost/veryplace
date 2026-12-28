package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Until when a task should be done.
 *
 * @param time empty when the user chose only a day
 */
@Embeddable
public record Due(
        @Column(name = "due_on") LocalDate date,
        @Column(name = "due_time") LocalTime time) {

    /** Without a time, a reminder comes in the morning of that day. */
    private static final LocalTime MORNING = LocalTime.of(9, 0);

    ZonedDateTime in(ZoneId timeZone) {
        return date.atTime(time == null ? MORNING : time).atZone(timeZone);
    }
}
