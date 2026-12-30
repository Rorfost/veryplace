package com.veryplace.sharing;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The content of everything of the kind {@link SharedItemKind#FILE}. The module {@code files} has it and implements this,
 * so {@code sharing} does not need to know that module.
 */
public interface SharedFiles {

    /** Empty when nobody can have the file now, for example because it is in the trash. Then its link is turned off. */
    Optional<SharedFile> find(UUID itemId);

    /** The files of a user that have a link, not the ones in the trash. The keys are the IDs of the links. */
    Map<UUID, UUID> findFilesWithLink(UUID ownerId);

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
