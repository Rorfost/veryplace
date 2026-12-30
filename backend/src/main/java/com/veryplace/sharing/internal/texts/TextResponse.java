package com.veryplace.sharing.internal.texts;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.internal.persistence.SharedTextEntity;
import com.veryplace.sharing.internal.persistence.TextFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A shared text of the user who is logged in.
 *
 * @param url the address that people share
 * @param name the end of the address that the user chose. Empty when it has only a code
 * @param title empty when the text has no title
 * @param status ACTIVE when the link works. Otherwise the first thing that stops it
 * @param blockReason why VeryPlace blocked it. Empty for all other texts
 * @param opensAt nobody can open the link before this time. Empty when it works at once
 * @param expiresAt when the link stops working. Empty when it has no end
 * @param hasPassword true when people need a password to open the link
 * @param maxOpens how often the link can be opened. Empty when there is no limit
 * @param openCount how often the link was opened
 */
record TextResponse(
        UUID id,
        String url,
        @Schema(nullable = true) String name,
        @Schema(nullable = true) String title,
        String content,
        TextFormat format,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) Instant opensAt,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        long openCount,
        Instant createdAt) {

    static TextResponse from(SharedItem item, String url, SharedTextEntity text) {
        return new TextResponse(
                item.id(),
                url,
                item.name(),
                text.getTitle(),
                text.getContent(),
                text.getFormat(),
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
