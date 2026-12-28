package com.veryplace.tasks.internal.persistence;

/** When a reminder comes. */
public enum ReminderKind {
    /** At 9:00 when the task has only a day. */
    AT_DUE_TIME,
    HOUR_BEFORE,
    DAY_BEFORE,

    /** At a time that the user chose. The task does not need a due date. */
    CUSTOM
}
