package com.veryplace.collections.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stops a program that fills our database. Nobody reaches this number by hand.
 *
 * <p>Call it before a transaction starts.
 */
@Component
@RequiredArgsConstructor
public class CollectionLimits {

    private static final RateLimit CHANGES = new RateLimit("collection-change", 1800, Duration.ofHours(1));

    /** One click can make 500 things. */
    private static final RateLimit SAVED_COPIES = new RateLimit("saved-copy", 20, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }

    public void checkSave(UUID accountId) {
        rateLimiter.check(SAVED_COPIES, accountId.toString());
    }
}
