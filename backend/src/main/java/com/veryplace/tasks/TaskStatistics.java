package com.veryplace.tasks;

import java.util.UUID;

/** The numbers of the tasks, for the module {@code admin}. Never a title or a description, because tasks are private. */
public interface TaskStatistics {

    /** The tasks of all users, open and done, without the trash. */
    long count();

    UserTaskNumbers countOf(UUID accountId);
}
