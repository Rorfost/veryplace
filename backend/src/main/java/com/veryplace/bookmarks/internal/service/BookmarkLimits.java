package com.veryplace.bookmarks.internal.service;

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
public class BookmarkLimits {

    private static final RateLimit NEW_BOOKMARKS = new RateLimit("bookmark-new", 300, Duration.ofHours(1));
    private static final RateLimit CHANGES = new RateLimit("bookmark-change", 1800, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    public void checkNew(UUID accountId) {
        rateLimiter.check(NEW_BOOKMARKS, accountId.toString());
    }

    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }
}
