package com.veryplace.votes.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Stops a program that fills our database. Nobody reaches this number by hand. */
@Component
@RequiredArgsConstructor
public class VoteLimits {

    private static final RateLimit CHANGES = new RateLimit("vote-change", 600, Duration.ofHours(1));

    private final RateLimiter rateLimiter;

    /** Call it before a transaction starts. */
    public void check(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }
}
