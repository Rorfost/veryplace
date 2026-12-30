package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class DefaultNewThings implements NewThings {

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final PlaceService placeService;
    private final AccessService access;

    @Override
    @Transactional(readOnly = true)
    public UUID findOwner(UUID accountId, UUID collectionId) {
        if (collectionId == null) {
            return accountId;
        }

        UUID ownerId = access.open(accountId, collections.findOfAnybody(collectionId), Right.EDIT)
                .map(CollectionEntity::getAccountId)
                .orElseThrow(CollectionNotFoundException::new);

        if (places.findIn(collectionId).size() >= PlaceService.MAX_THINGS) {
            throw new CollectionFullException();
        }

        return ownerId;
    }

    @Override
    @Transactional
    public void add(UUID accountId, UUID collectionId, ThingKind kind, UUID thingId) {
        if (collectionId != null) {
            placeService.addNew(accountId, collectionId, new ThingReference(kind, thingId));
        }
    }
}
