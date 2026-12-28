package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * What the user chose for the reminder of a task.
 *
 * @param at only for {@link ReminderKind#CUSTOM}
 */
@Embeddable
public record Reminder(
        @Enumerated(EnumType.STRING) @Column(name = "reminder")
        ReminderKind kind,

        @Column(name = "reminder_local") LocalDateTime at) {

    public boolean needsDueDate() {
        return kind != ReminderKind.CUSTOM;
    }

    /** @param due may be empty only for {@link ReminderKind#CUSTOM} */
    Instant momentFor(Due due, ZoneId timeZone) {
        return switch (kind) {
            case AT_DUE_TIME -> due.in(timeZone).toInstant();
            case HOUR_BEFORE -> due.in(timeZone).minusHours(1).toInstant();
            case DAY_BEFORE -> due.in(timeZone).minusDays(1).toInstant();
            case CUSTOM -> at.atZone(timeZone).toInstant();
        };
    }
}
