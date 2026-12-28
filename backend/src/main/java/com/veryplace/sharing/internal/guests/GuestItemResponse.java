package com.veryplace.sharing.internal.guests;

import com.veryplace.sharing.internal.access.GuestItem;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * Something that a guest just shared.
 *
 * @param shortUrl the address that people share
 * @param expiresAt when it stops working, if it does not move into an account before
 */
record GuestItemResponse(
        UUID id,

        @Schema(
                description =
                        "Keep it secret, and keep it in the browser. Whoever has it can delete the item, or move it"
                                + " into an account. We show it only this one time.")
        String key,

        String shortUrl,
        Instant expiresAt) {

    static GuestItemResponse from(GuestItem item, String shortUrl) {
        return new GuestItemResponse(item.id(), item.key(), shortUrl, item.expiresAt());
    }

    /** Leaves the key out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "GuestItemResponse[hidden]";
    }
}
