package com.veryplace.tasks.dashboard;

import java.util.List;
import java.util.UUID;

/** What a user should do next. */
public interface DueTasks {

    /** The open tasks that are late or due in the next 7 days, in the order of their due date. */
    List<DueTask> find(UUID accountId, int max);
}
