package com.veryplace.collections;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The pictures on collections. The module {@code files} keeps the pictures, and this module knows where they are. Check
 * before with {@link OpenCollections} who asks.
 */
public interface Covers {

    /** Empty without an own picture, and for a collection in the trash. */
    Optional<UUID> findPicture(UUID collectionId);

    /** Takes the place of the cover from before. Call it in the transaction that saves the picture. */
    void usePicture(UUID ownerId, UUID collectionId, UUID pictureId);

    /**
     * For the preview in a chat. Everybody can see the picture when the collection has a link that opens at once: without a
     * password, a limit or a surprise.
     *
     * @return whose picture this is
     */
    Optional<UUID> findOwnerOfPublic(UUID pictureId);

    /** Where everybody finds the picture. {@code null} without one. */
    static String publicUrl(UUID pictureId) {
        return pictureId == null ? null : "/api/v1/shared-covers/" + pictureId;
    }

    /** All own pictures of a user: the ID of each one and the name of its collection. */
    Map<UUID, String> findAllOf(UUID ownerId);

    /** The ones among these pictures that are on a collection, also on one in the trash. */
    Set<UUID> findUsed(Collection<UUID> pictureIds);
}
