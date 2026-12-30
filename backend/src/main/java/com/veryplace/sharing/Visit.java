package com.veryplace.sharing;

import java.util.UUID;

/**
 * Somebody opened a shared item and may see its parts now.
 *
 * @param itemId the shared item, so the link
 * @param contentId what the link opens, such as a collection
 * @param canEdit true when the owner lets everybody edit who has the link and a login
 * @param pictureKey opens only the pictures of this visit, so it can be a part of an address
 */
public record Visit(
        UUID itemId, SharedItemKind kind, UUID ownerId, UUID contentId, boolean canEdit, String pictureKey) {

    /** Our website puts the ID of a picture behind it. */
    public String addressOfPicturesIn(UUID noteId) {
        return addressOfPictures(pictureKey, noteId);
    }

    public static String addressOfPictures(String pictureKey, UUID noteId) {
        return "/api/v1/shared-pictures/%s/notes/%s/pictures/".formatted(pictureKey, noteId);
    }
}
