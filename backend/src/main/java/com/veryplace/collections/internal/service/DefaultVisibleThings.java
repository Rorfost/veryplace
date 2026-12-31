package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultVisibleThings implements VisibleThings {

    private final PlaceRepository places;
    private final AllThings things;

    @Override
    @Transactional(readOnly = true)
    public boolean canVisitorsSee(UUID collectionId, ThingKind kind, UUID thingId) {
        return places.findOwnerOfPublic(collectionId, kind, thingId)
                .filter(ownerId -> isThere(ownerId, new ThingReference(kind, thingId)))
                .isPresent();
    }

    /** Not in the trash, and nothing that VeryPlace stopped. */
    private boolean isThere(UUID ownerId, ThingReference thing) {
        List<ThingReference> only = List.of(thing);

        return !things.findExisting(ownerId, only).isEmpty()
                && things.findHidden(ownerId, only).isEmpty();
    }
}
