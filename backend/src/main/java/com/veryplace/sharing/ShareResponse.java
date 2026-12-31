package com.veryplace.sharing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * The link to something that exists also without it, such as a file or a note.
 *
 * @param url the address that people share
 * @param name the end of the address that the user chose. Empty when it has only a code
 * @param status ACTIVE when the link works. Otherwise the first thing that stops it
 * @param blockReason why VeryPlace blocked it. Empty for all other links
 * @param opensAt nobody can open the link before this time. Empty when it works at once
 * @param expiresAt when the link stops working. Empty when it has no end
 * @param hasPassword true when people need a password
 * @param maxOpens how often people can open the link, or download the file behind it. Empty when there is no limit
 * @param openCount how often people opened the link, or downloaded the file behind it
 * @param visitorsCanEdit true when everybody can edit who has the link and a login. False means that they can view
 */
public record ShareResponse(
        String url,
        @Schema(nullable = true) String name,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) Instant opensAt,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        long openCount,
        boolean visitorsCanEdit,
        Instant createdAt) {

    /** @param share {@code null} for something without a link */
    public static ShareResponse from(ShareLink share) {
        if (share == null) {
            return null;
        }

        SharedItem item = share.item();

        return new ShareResponse(
                share.url(),
                item.name(),
                item.status(),
                item.blockReason(),
                item.opensAt(),
                item.expiresAt(),
                item.hasPassword(),
                item.maxOpens(),
                item.openCount(),
                item.visitorsCanEdit(),
                item.createdAt());
    }
}
