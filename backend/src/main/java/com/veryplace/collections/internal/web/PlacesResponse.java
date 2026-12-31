package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.Place;
import java.util.List;
import java.util.UUID;

/** In which collections one thing is. */
record PlacesResponse(List<PlaceResponse> items) {

    /** @param isPrivate visitors of this collection do not see the thing */
    record PlaceResponse(UUID placeId, UUID collectionId, boolean isPrivate) {}

    static PlacesResponse from(List<Place> places) {
        return new PlacesResponse(places.stream()
                .map(place -> new PlaceResponse(place.id(), place.collectionId(), place.isPrivate()))
                .toList());
    }
}
