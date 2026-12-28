package com.veryplace.tasks.internal.persistence;

import lombok.RequiredArgsConstructor;

/** The order of open tasks. Done tasks always start with the one that was done last. */
@RequiredArgsConstructor
public enum TaskSort {
    /** On the same day, tasks with a time come first. Tasks without a date come last. */
    DUE_DATE(Columns.DUE + ", " + Columns.PRIORITY + ", " + Columns.NEWEST),
    PRIORITY(Columns.PRIORITY + ", " + Columns.DUE + ", " + Columns.NEWEST),
    NEWEST(Columns.NEWEST);

    /** Columns for the database. Each one starts with its smallest value, and the last one is unique. */
    final String columns;

    private static final class Columns {

        static final String DUE = "coalesce(due_on, 'infinity'), coalesce(due_time, '24:00')";
        static final String PRIORITY = "array_position(ARRAY['HIGH', 'MEDIUM', 'LOW', 'NONE'], priority)";
        static final String NEWEST = "-extract(epoch FROM created_at), id";
    }
}
