package com.veryplace.tasks.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** Which moment a reminder has. */
class ReminderTests {

    private static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");
    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    private static final Due AT_TEN = new Due(LocalDate.of(2030, 6, 15), LocalTime.of(10, 0));
    private static final Due ALL_DAY = new Due(LocalDate.of(2030, 6, 15), null);

    @Test
    void countsFromTheDueTime() {
        assertThat(moment(ReminderKind.AT_DUE_TIME, AT_TEN, KOLKATA)).isEqualTo("2030-06-15T04:30:00Z");
        assertThat(moment(ReminderKind.HOUR_BEFORE, AT_TEN, KOLKATA)).isEqualTo("2030-06-15T03:30:00Z");
        assertThat(moment(ReminderKind.DAY_BEFORE, AT_TEN, KOLKATA)).isEqualTo("2030-06-14T04:30:00Z");
    }

    @Test
    void withoutATimeItCountsFromNineInTheMorning() {
        assertThat(moment(ReminderKind.AT_DUE_TIME, ALL_DAY, KOLKATA)).isEqualTo("2030-06-15T03:30:00Z");
        assertThat(moment(ReminderKind.DAY_BEFORE, ALL_DAY, KOLKATA)).isEqualTo("2030-06-14T03:30:00Z");
    }

    @Test
    void aCustomTimeDoesNotNeedADueDate() {
        var reminder = new Reminder(ReminderKind.CUSTOM, LocalDateTime.of(2030, 6, 1, 18, 15));

        assertThat(reminder.momentFor(null, KOLKATA)).isEqualTo("2030-06-01T12:45:00Z");
        assertThat(reminder.momentFor(AT_TEN, KOLKATA)).isEqualTo("2030-06-01T12:45:00Z");
    }

    /** In Germany, the clock goes from 2:00 to 3:00 on 31 March 2030. */
    @Test
    void knowsWhenTheClocksChange() {
        var dayAfter = new Due(LocalDate.of(2030, 3, 31), LocalTime.of(10, 0));
        var rightAfter = new Due(LocalDate.of(2030, 3, 31), LocalTime.of(3, 30));

        // One day before is still 10:00, although only 23 hours are between them.
        assertThat(moment(ReminderKind.AT_DUE_TIME, dayAfter, BERLIN)).isEqualTo("2030-03-31T08:00:00Z");
        assertThat(moment(ReminderKind.DAY_BEFORE, dayAfter, BERLIN)).isEqualTo("2030-03-30T09:00:00Z");

        // One hour before is a real hour.
        assertThat(moment(ReminderKind.AT_DUE_TIME, rightAfter, BERLIN)).isEqualTo("2030-03-31T01:30:00Z");
        assertThat(moment(ReminderKind.HOUR_BEFORE, rightAfter, BERLIN)).isEqualTo("2030-03-31T00:30:00Z");
    }

    private static Instant moment(ReminderKind kind, Due due, ZoneId timeZone) {
        return new Reminder(kind, null).momentFor(due, timeZone);
    }
}
