package com.veryplace.collections;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.Optional;
import java.util.UUID;

/**
 * Collections, notes and files that somebody reports who can open them without a public link, for the module
 * {@code feedback}. It never gives their content.
 */
public interface ReportedThings {

    /** @return whose thing it is. Empty when this account cannot open it, and for a thing of its own */
    Optional<UUID> findOwner(UUID accountId, SharedItemKind kind, UUID thingId);

    /**
     * Only for an email to the owner. Never show the name to an admin.
     *
     * @return an empty text for a thing without a name. Nothing when the thing is gone or in the trash
     */
    Optional<String> findName(UUID ownerId, SharedItemKind kind, UUID thingId);

    Optional<UUID> findLink(UUID ownerId, SharedItemKind kind, UUID thingId);

    /**
     * Call it before {@link SharingService#block(UUID, BlockReason)}. As long as the link is blocked, nobody but the owner
     * opens the thing, also not the people in its list.
     *
     * @return the ID of the link. A thing without a link gets one that is turned off
     */
    UUID findOrMakeLink(UUID ownerId, SharedItemKind kind, UUID thingId);
}
