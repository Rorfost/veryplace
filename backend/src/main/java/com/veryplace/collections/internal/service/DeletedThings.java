package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.common.ItemsDeleted;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Takes things out of all collections when they are gone for good. A thing in the trash keeps its places. */
@Component
@RequiredArgsConstructor
class DeletedThings {

    private final PlaceRepository places;

    /** In the same transaction. So a place never waits for a thing that nobody can bring back. */
    @EventListener
    void takeOut(ItemsDeleted event) {
        places.deletePlacesOf(event.accountId(), event.itemIds());
    }
}
