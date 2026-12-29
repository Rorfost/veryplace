package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.Place;
import java.util.List;
import java.util.UUID;

/** In which collections one thing is. */
record PlacesResponse(List<PlaceResponse> items) {

    record PlaceResponse(UUID placeId, UUID collectionId) {}

    static PlacesResponse from(List<Place> places) {
        return new PlacesResponse(places.stream()
                .map(place -> new PlaceResponse(place.id(), place.collectionId()))
                .toList());
    }
}
