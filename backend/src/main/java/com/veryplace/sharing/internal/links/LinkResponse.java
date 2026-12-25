package com.veryplace.sharing.internal.links;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A short link of the user who is logged in.
 *
 * @param shortUrl the address that people share
 * @param targetUrl the page that it opens
 * @param expiresAt when it stops working. Empty when it has no end
 * @param hasPassword true when people need a password to open it
 * @param maxOpens how often it can be opened. Empty when there is no limit
 */
record LinkResponse(
        UUID id,
        String shortUrl,
        String targetUrl,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        Instant createdAt) {}
