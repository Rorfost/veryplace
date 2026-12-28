package com.veryplace.tasks.internal.persistence;

import lombok.RequiredArgsConstructor;

/** The order of open tasks. Done tasks always start with the one that was done last. */
@RequiredArgsConstructor
public enum TaskSort {
    NEWEST("-extract(epoch FROM created_at), id"),
    PRIORITY("array_position(ARRAY['HIGH', 'MEDIUM', 'LOW', 'NONE'], priority), -extract(epoch FROM created_at), id");

    /** Columns for the database. Each one starts with its smallest value, and the last one is unique. */
    final String columns;
}
