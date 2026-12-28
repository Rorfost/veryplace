package com.veryplace.tags.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stops a program that creates and changes tags again and again. Nobody reaches this number by hand.
 *
 * <p>Call it before a transaction starts.
 */
@Component
@RequiredArgsConstructor
public class TagLimits {

    private static final RateLimit CHANGES = new RateLimit("tag-change", 600, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }
}
