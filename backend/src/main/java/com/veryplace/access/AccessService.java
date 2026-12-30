package com.veryplace.access;

import java.util.Optional;
import java.util.UUID;

/**
 * The one place that decides what an account may do with a thing. A person gets a right directly or through a collection, and
 * the highest one counts.
 */
public interface AccessService {

    /**
     * Lets a thing through only when the account has this right.
     *
     * @param found the thing, without a look at its owner. Empty when it does not exist or is in the trash
     * @return empty when the account has no right at all. Then answer the same as for a thing that does not exist
     * @throws RightTooLowException when the account can open the thing, but the right is too low
     */
    <T extends OwnedThing> Optional<T> open(UUID accountId, Optional<T> found, Right needed);

    /** For the answer to somebody who may open the thing. */
    MyAccess describe(UUID accountId, OwnedThing thing);
}
