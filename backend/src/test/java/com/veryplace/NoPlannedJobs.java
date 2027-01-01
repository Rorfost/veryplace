package com.veryplace;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;

/**
 * In the tests, no background job starts by itself. The first ones would start one minute after the app, in the middle of
 * the tests, and do the work that a test waits for. A test can still start every job.
 */
@TestComponent
class NoPlannedJobs {

    private final ScheduledTaskHolder planned;

    NoPlannedJobs(ScheduledTaskHolder planned) {
        this.planned = planned;
    }

    @EventListener(ApplicationReadyEvent.class)
    void cancelAll() {
        planned.getScheduledTasks().forEach(ScheduledTask::cancel);
    }
}
