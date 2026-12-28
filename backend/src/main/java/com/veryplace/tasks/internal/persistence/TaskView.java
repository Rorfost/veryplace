package com.veryplace.tasks.internal.persistence;

import lombok.RequiredArgsConstructor;

/** The tasks that a list shows. All of them except DONE have only open tasks. */
@RequiredArgsConstructor
public enum TaskView {
    OPEN("done_at IS NULL"),

    /** The day is over. A task for today at 9:00 is still in TODAY at 10:00. */
    OVERDUE("done_at IS NULL AND due_on < today"),
    TODAY("done_at IS NULL AND due_on = today"),
    UPCOMING("done_at IS NULL AND due_on > today"),

    /** Everything late, today and in the 7 days after it. */
    SOON("done_at IS NULL AND due_on <= today + 7"),
    NO_DATE("done_at IS NULL AND due_on IS NULL"),
    DONE("done_at IS NOT NULL");

    /** The condition for the database. */
    final String condition;
}
