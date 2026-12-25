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
 */
record LinkResponse(
        UUID id,
        String shortUrl,
        String targetUrl,
        @Schema(nullable = true) Instant expiresAt,
        Instant createdAt) {}
