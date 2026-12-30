package com.veryplace.collections;

import java.util.Optional;
import java.util.UUID;

/** Copies the picture of a cover for somebody who saves a copy of the collection. The module {@code files} implements it. */
public interface CoverCopies {

    /**
     * Call it in the transaction that makes the copy.
     *
     * @return the ID of the new picture. Empty when it does not fit into the space of the account
     */
    Optional<UUID> copy(UUID ownerId, UUID pictureId, UUID accountId);
}
