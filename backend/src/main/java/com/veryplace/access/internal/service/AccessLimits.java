package com.veryplace.access.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stops a program that tries many usernames or shares with many strangers.
 *
 * <p>Call it before a transaction starts.
 */
@Component
@RequiredArgsConstructor
public class AccessLimits {

    private static final RateLimit NEW_PEOPLE = new RateLimit("access-new", 100, Duration.ofHours(1));

    private static final RateLimit CHANGES = new RateLimit("access-change", 600, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkNew(UUID accountId) {
        rateLimiter.check(NEW_PEOPLE, accountId.toString());
    }

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }
}
