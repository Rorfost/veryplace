package com.veryplace.tasks.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stops a program that fills our database. Nobody reaches these numbers by hand.
 *
 * <p>Call it before a transaction starts.
 */
@Component
@RequiredArgsConstructor
public class TaskLimits {

    private static final RateLimit NEW_TASKS = new RateLimit("task-new", 300, Duration.ofHours(1));
    private static final RateLimit CHANGES = new RateLimit("task-change", 1800, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkNew(UUID accountId) {
        rateLimiter.check(NEW_TASKS, accountId.toString());
    }

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }
}
