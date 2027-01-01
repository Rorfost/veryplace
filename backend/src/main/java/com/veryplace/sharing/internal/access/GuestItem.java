package com.veryplace.sharing.internal.access;

import java.time.Instant;
import java.util.UUID;

/**
 * Something that a guest just shared.
 *
 * @param key only the guest gets it, and only now. We save only its hash
 * @param path the public link without the domain, such as "/s/k7m2xq9r" or "/s/my-guide"
 */
public record GuestItem(UUID id, String key, String path, Instant expiresAt) {

    /** Leaves the key out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "GuestItem[id=%s]".formatted(id);
    }
}
