package com.veryplace.sharing.internal.links;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A short link of the user who is logged in.
 *
 * @param shortUrl the address that people share
 * @param name the end of the address that the user chose. Empty when it has only a code
 * @param targetUrl the page that it opens
 * @param status ACTIVE when it works. Otherwise the first thing that stops it
 * @param blockReason why VeryPlace blocked it. Empty for all other links
 * @param opensAt nobody can open the link before this time. Empty when it works at once
 * @param expiresAt when it stops working. Empty when it has no end
 * @param hasPassword true when people need a password to open it
 * @param maxOpens how often it can be opened. Empty when there is no limit
 * @param openCount how often it was opened
 */
record LinkResponse(
        UUID id,
        String shortUrl,
        @Schema(nullable = true) String name,
        String targetUrl,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) Instant opensAt,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        long openCount,
        Instant createdAt) {

    static LinkResponse from(SharedItem item, String shortUrl, String targetUrl) {
        return new LinkResponse(
                item.id(),
                shortUrl,
                item.name(),
                targetUrl,
                item.status(),
                item.blockReason(),
                item.opensAt(),
                item.expiresAt(),
                item.hasPassword(),
                item.maxOpens(),
                item.openCount(),
                item.createdAt());
    }
}
