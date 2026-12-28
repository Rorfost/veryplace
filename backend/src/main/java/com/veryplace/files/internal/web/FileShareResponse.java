package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.FileShare;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * The link to a file.
 *
 * @param url the address that people share
 * @param name the end of the address that the user chose. Empty when it has only a code
 * @param status ACTIVE when the link works. Otherwise the first thing that stops it
 * @param blockReason why VeryPlace blocked it. Empty for all other links
 * @param expiresAt when the link stops working. Empty when it has no end
 * @param hasPassword true when people need a password to download the file
 * @param maxOpens how often people can download the file. Empty when there is no limit
 * @param openCount how often people downloaded the file
 */
record FileShareResponse(
        String url,
        @Schema(nullable = true) String name,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        long openCount,
        Instant createdAt) {

    static FileShareResponse from(FileShare share) {
        SharedItem item = share.item();

        return new FileShareResponse(
                share.url(),
                item.name(),
                item.status(),
                item.blockReason(),
                item.expiresAt(),
                item.hasPassword(),
                item.maxOpens(),
                item.openCount(),
                item.createdAt());
    }
}
