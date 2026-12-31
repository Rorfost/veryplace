package com.veryplace.sharing.internal.texts;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.internal.persistence.TextFormat;
import com.veryplace.sharing.internal.persistence.TextPreview;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * One text in the list of its owner. The same as {@link TextResponse}, but with only the start of the content.
 *
 * @param preview at most the first 200 characters. Ask for the text itself before you change it
 */
record TextPreviewResponse(
        UUID id,
        String url,
        @Schema(nullable = true) String name,
        @Schema(nullable = true) String title,
        String preview,
        TextFormat format,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) Instant opensAt,
        @Schema(nullable = true) Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Integer maxOpens,
        long openCount,
        Instant createdAt) {

    static TextPreviewResponse from(SharedItem item, String url, TextPreview text) {
        return new TextPreviewResponse(
                item.id(),
                url,
                item.name(),
                text.title(),
                text.start(),
                text.format(),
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
