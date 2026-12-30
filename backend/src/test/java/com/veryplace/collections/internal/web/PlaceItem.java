package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.PlaceService;
import com.veryplace.collections.internal.service.ThingReference;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A thing in a collection. */
@TestComponent
public class PlaceItem implements SharedPrivateItem {

    private final CollectionService collections;
    private final PlaceService places;
    private final JdbcClient jdbc;

    PlaceItem(CollectionService collections, PlaceService places, JdbcClient jdbc) {
        this.collections = collections;
        this.places = places;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}/things/{placeId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID noteId = CollectionItem.insertNote(jdbc, ownerId);
        UUID collectionId = collections
                .create(ownerId, "Trips " + UUID.randomUUID(), null)
                .collection()
                .getId();

        places.add(ownerId, collectionId, List.of(new ThingReference(ThingKind.NOTE, noteId)));

        UUID placeId =
                places.findPlacesOf(ownerId, ThingKind.NOTE, noteId).getFirst().id();

        jdbc.sql("UPDATE collections SET taking = 'OPEN' WHERE id = ?")
                .param(collectionId)
                .update();

        return "/api/v1/collections/%s/things/%s".formatted(collectionId, placeId);
    }

    /** Only something that was taken out can come back. An editor can only put back the own ones. */
    @Override
    public String createFor(String address, UUID ownerId) {
        String created = create(ownerId);

        if (address.endsWith("/put-back")) {
            String[] parts = created.split("/");
            places.remove(ownerId, UUID.fromString(parts[4]), UUID.fromString(parts[6]));
        }

        return created;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/collections/{collectionId}/things/{placeId}", "{\"afterPlaceId\": null}",
                "PUT /api/v1/collections/{collectionId}/things/{placeId}/work-place", "{\"places\": 3}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        UUID placeId = UUID.fromString(address.substring(address.lastIndexOf('/') + 1));

        return Optional.of(jdbc.sql("SELECT CAST(p AS TEXT) FROM collection_things p WHERE id = ?")
                .param(placeId)
                .query(String.class)
                .optional()
                .orElse("not in the collection"));
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "POST /api/v1/collections/{collectionId}/things/{placeId}/take", Right.VIEW,
                "PUT /api/v1/collections/{collectionId}/things/{placeId}/work-place", Right.EDIT,
                "PATCH /api/v1/collections/{collectionId}/things/{placeId}", Right.EDIT,
                "DELETE /api/v1/collections/{collectionId}/things/{placeId}", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, UUID.fromString(address.split("/")[4]));
    }
}
