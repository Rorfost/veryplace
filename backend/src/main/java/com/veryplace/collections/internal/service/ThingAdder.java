package com.veryplace.collections.internal.service;

import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Puts things that a user has already into a collection.
 *
 * <p>In a collection of somebody else, a copy goes in, and it belongs to the owner. So the original stays private, and
 * nobody can take the thing away from the others later.
 */
@Service
@RequiredArgsConstructor
public class ThingAdder {

    /** A link and a text have their own address and their own visitors, so a copy would be another link. */
    private static final Set<ThingKind> WITH_COPIES =
            EnumSet.of(ThingKind.NOTE, ThingKind.FILE, ThingKind.BOOKMARK, ThingKind.TASK);

    private final NewThings newThings;
    private final PlaceService places;
    private final AllThings things;

    /** Do not call it inside a transaction. When one thing fails, the ones before it stay. */
    public void add(UUID accountId, UUID collectionId, List<ThingReference> added) {
        UUID ownerId = newThings.findOwner(accountId, collectionId);

        if (accountId.equals(ownerId)) {
            places.add(accountId, collectionId, added);
            return;
        }

        List<ThingReference> originals = added.stream().distinct().toList();

        if (!originals.stream().map(ThingReference::kind).allMatch(WITH_COPIES::contains)) {
            throw new ThingWithoutCopyException();
        }

        if (!things.findExisting(accountId, originals).containsAll(originals)) {
            throw new ThingNotFoundException();
        }

        for (ThingReference original : originals) {
            things.copy(
                    accountId,
                    original,
                    ownerId,
                    copyId -> newThings.add(accountId, collectionId, original.kind(), copyId));
        }
    }
}
