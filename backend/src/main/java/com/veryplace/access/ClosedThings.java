package com.veryplace.access;

import java.util.Set;
import java.util.UUID;

/**
 * The owner can close a thing for everybody else and open it again later, and nothing is lost. The people stay in the list,
 * but they cannot open the thing.
 *
 * <p>This module does not know links, so the caller turns off the link too.
 */
public interface ClosedThings {

    /**
     * Does nothing when it is closed already.
     *
     * @param hadLink true when the link was open until now. {@link #open} gives it back
     */
    void close(UUID ownerId, AccessKind kind, UUID itemId, boolean hadLink);

    /** @return true when the link was open before and has to open again. False when the thing was not closed */
    boolean open(UUID ownerId, AccessKind kind, UUID itemId);

    /** The things of this kind that the owner closed. */
    Set<UUID> find(UUID ownerId, AccessKind kind);
}
