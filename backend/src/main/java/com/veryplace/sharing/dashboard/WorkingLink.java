package com.veryplace.sharing.dashboard;

import java.time.Instant;
import java.util.UUID;

/**
 * @param shortUrl the address that people share
 * @param targetUrl the page that it opens
 * @param expiresAt empty when it has no end
 * @param maxOpens empty when there is no limit
 */
public record WorkingLink(
        UUID id,
        String shortUrl,
        String targetUrl,
        Instant expiresAt,
        Integer maxOpens,
        long openCount,
        Instant createdAt) {}
