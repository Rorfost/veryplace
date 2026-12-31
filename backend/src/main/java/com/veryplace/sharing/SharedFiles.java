package com.veryplace.sharing;

import java.util.Optional;
import java.util.UUID;

/**
 * The content of everything of the kind {@link SharedItemKind#FILE}. The module {@code files} has it and implements this,
 * so {@code sharing} does not need to know that module.
 */
public interface SharedFiles {

    /** Empty when nobody can have the file now, for example because it is in the trash. Then its link is turned off. */
    Optional<SharedFile> find(UUID itemId);

    /**
     * The link in the share box of a file is gone, and another one took its place.
     *
     * @param itemId {@code null} when the file has no link any more
     */
    void changeMainLink(UUID ownerId, UUID fileId, UUID itemId);

    /** The same as {@link SharingService#shareTurnedOff}. The file has no link yet. Returns the ID of the link. */
    UUID makeTurnedOffLink(UUID ownerId, UUID fileId);

    /**
     * Lets one visitor download the file in the next minutes. Only {@link SharingService#open} may run this, because it
     * checks if the visitor may have the file.
     *
     * @return the address of the content, such as "/api/v1/shared-files/…"
     */
    String allowDownload(UUID itemId);

    /**
     * The same for a file in a shared collection. Only the module {@code collections} may run this, because it checks if
     * visitors may see the file.
     */
    String allowDownload(Visit visit, UUID fileId);
}
