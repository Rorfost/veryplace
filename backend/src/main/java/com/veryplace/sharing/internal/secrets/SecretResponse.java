package com.veryplace.sharing.internal.secrets;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.internal.persistence.SecretInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A secret of the user who is logged in. It never has the content, not even locked.
 *
 * @param url the address without the key. It opens nothing alone, so only the browser that made the secret can show the
 *     complete link
 * @param label empty when the secret has no label
 * @param status ACTIVE when somebody can still open it. Otherwise the first thing that stops it
 * @param blockReason why VeryPlace blocked it. Empty for all other secrets
 * @param expiresAt nobody can open it after this time
 * @param hasPassword true when people also need a password
 * @param openedAt when somebody opened it. Empty when nobody did
 */
record SecretResponse(
        UUID id,
        String url,
        @Schema(nullable = true) String label,
        SharedItemStatus status,
        @Schema(nullable = true) BlockReason blockReason,
        Instant expiresAt,
        boolean hasPassword,
        @Schema(nullable = true) Instant openedAt,
        Instant createdAt) {

    static SecretResponse from(SharedItem item, String url, SecretInfo secret) {
        return new SecretResponse(
                item.id(),
                url,
                secret.label(),
                item.status(),
                item.blockReason(),
                item.expiresAt(),
                item.hasPassword(),
                secret.openedAt(),
                item.createdAt());
    }
}
