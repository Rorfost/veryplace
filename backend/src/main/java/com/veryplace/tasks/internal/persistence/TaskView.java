package com.veryplace.tasks.internal.persistence;

import lombok.RequiredArgsConstructor;

/** The tasks that a list shows. */
@RequiredArgsConstructor
public enum TaskView {
    OPEN("done_at IS NULL"),
    DONE("done_at IS NOT NULL");

    /** The condition for the database. */
    final String condition;
}
