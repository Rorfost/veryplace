package com.veryplace.community.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Stops programs that follow everybody, or that copy all public pages. Nobody reaches these numbers by hand. */
@Component
@RequiredArgsConstructor
public class CommunityLimits {

    private static final RateLimit CHANGES = new RateLimit("community-change", 300, Duration.ofHours(1));

    /** High enough for a college, where many people share one network. */
    private static final RateLimit PAGES = new RateLimit("public-collections", 1000, Duration.ofMinutes(10));

    private final RateLimiter rateLimiter;

    /** Call it before a transaction starts. */
    public void checkChange(UUID accountId) {
        rateLimiter.check(CHANGES, accountId.toString());
    }

    /** @param visitorAddress the network address, because these pages need no login */
    public void checkPage(String visitorAddress) {
        rateLimiter.check(PAGES, visitorAddress);
    }
}
