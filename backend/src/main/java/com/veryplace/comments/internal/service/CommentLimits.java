package com.veryplace.comments.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Stops a program that fills our database. Nobody reaches this number by hand. */
@Component
@RequiredArgsConstructor
public class CommentLimits {

    private static final RateLimit NEW_COMMENTS = new RateLimit("new-comment", 120, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    /** Call it before a transaction starts. */
    public void checkNew(UUID accountId) {
        rateLimiter.check(NEW_COMMENTS, accountId.toString());
    }
}
