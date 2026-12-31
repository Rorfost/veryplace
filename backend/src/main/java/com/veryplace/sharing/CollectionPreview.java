package com.veryplace.sharing;

import java.util.UUID;

/**
 * What everybody can know about a collection before opening it, such as a chat app.
 *
 * @param pattern the name of one of our patterns. {@code null} without one
 * @param pictureId the own picture on the cover. {@code null} without one
 */
public record CollectionPreview(String name, String pattern, UUID pictureId) {

    /** Leaves out the name, because it is private and this could appear in the logs. */
    @Override
    public String toString() {
        return "CollectionPreview[hidden]";
    }
}
