package com.veryplace.notes.internal.service;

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
public class NoteLimits {

    private static final RateLimit NEW_NOTES = new RateLimit("note-new", 1000, Duration.ofHours(1));

    /** The website saves a note again and again while the user types. */
    private static final RateLimit CHANGES = new RateLimit("note-change", 3600, Duration.ofHours(1));

    /** The website searches while the user types. */
    private static final RateLimit SEARCHES = new RateLimit("note-search", 1800, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkNew(UUID accountId) {
        rateLimiter.check(NEW_NOTES, accountId.toString());
    }

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }

    public void checkSearch(UUID accountId) {
        rateLimiter.check(SEARCHES, accountId.toString());
    }
}
