package com.veryplace.files;

import java.io.InputStream;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Pictures inside of something else, such as a note. They use the space of the owner like every file, but are not in the
 * list of files.
 *
 * <p>The module that has the other thing decides who may see a picture, and tells with {@link PictureUsers} if it still
 * needs it.
 */
public interface PartPictures {

    /**
     * Draws the picture again, so nothing else from the file is left, such as the place of a photo. It can take seconds, so
     * do not call it inside a transaction.
     *
     * @param uploaderId somebody else than the owner only for a thing of the owner
     * @param afterSaving gets the ID, in the transaction that saves the picture. When it fails, there is no picture
     * @throws InvalidPictureException when this is not a picture that we can read
     */
    SavedPicture save(UUID ownerId, UUID uploaderId, InputStream content, Consumer<UUID> afterSaving);

    /**
     * A JPEG. Check before who may see it. Do not call it inside a transaction, because the content comes from the storage.
     *
     * @param viewerId {@code null} for a visitor without an account
     */
    Optional<byte[]> open(UUID ownerId, UUID pictureId, UUID viewerId);

    /**
     * Copies for somebody else. They need no new space in the storage. Call it in a transaction.
     *
     * @return the ID of the copy of each picture. One that does not fit into the space anymore is missing
     */
    Map<UUID, UUID> copy(UUID ownerId, Collection<UUID> pictureIds, UUID accountId);
}
