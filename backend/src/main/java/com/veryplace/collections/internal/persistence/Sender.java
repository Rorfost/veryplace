package com.veryplace.collections.internal.persistence;

import java.util.UUID;

/**
 * Who sends something for a collection. A browser keeps its key when the person logs in, so then both are here.
 *
 * @param accountId {@code null} without an account
 * @param keyHash the secret key of the browser. {@code null} when it has none
 * @param name what somebody without an account typed. {@code null} with an account
 */
public record Sender(UUID accountId, byte[] keyHash, String name) {

    /** Leaves out the name and the key, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Sender[accountId=%s]".formatted(accountId);
    }
}
