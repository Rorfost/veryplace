package com.veryplace.account;

import java.io.InputStream;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Profile photos for people without a login. The module {@code profiles} checks before if the user shows the photo. */
public interface PublicPhotos {

    /** The photo that the user has now. Empty without one, and when no storage service is connected. */
    Optional<UUID> findCurrent(UUID accountId);

    /** The same for many users. Leaves out users without a photo. */
    Map<UUID, UUID> findCurrent(Collection<UUID> accountIds);

    /**
     * The content, as JPEG. Always close it, and do not call this inside a transaction.
     *
     * @return empty when the user does not have this photo anymore
     */
    Optional<InputStream> openForEverybody(UUID accountId, UUID photoId);
}
