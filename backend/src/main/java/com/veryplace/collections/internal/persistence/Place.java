package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.time.Instant;
import java.util.UUID;

/**
 * One place in a collection. The thing can be in the trash.
 *
 * @param sectionId empty for the things above the first heading
 * @param isPrivate only the owner sees it, also when the collection has a link
 * @param addedBy empty for the owner. See {@link com.veryplace.account.AccountDataRemover#SOMEBODY_WHO_LEFT}
 * @param addedByName the name of somebody without an account, who sent it with a link. The owner kept it
 * @param newsAt the last time that the thing was new here or changed
 * @param newsBy who did that. Empty for the owner
 */
public record Place(
        UUID id,
        UUID collectionId,
        ThingKind kind,
        UUID thingId,
        UUID sectionId,
        boolean isPrivate,
        UUID addedBy,
        String addedByName,
        Instant newsAt,
        UUID newsBy) {}
