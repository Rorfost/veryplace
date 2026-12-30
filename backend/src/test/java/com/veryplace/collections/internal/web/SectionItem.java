package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.SectionService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A heading in a collection. */
@TestComponent
public class SectionItem implements SharedPrivateItem {

    private final CollectionService collections;
    private final SectionService sections;
    private final JdbcClient jdbc;

    SectionItem(CollectionService collections, SectionService sections, JdbcClient jdbc) {
        this.collections = collections;
        this.sections = sections;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}/sections/{sectionId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID collectionId = collections
                .create(ownerId, "Trips " + UUID.randomUUID(), null)
                .collection()
                .getId();

        return "/api/v1/collections/%s/sections/%s"
                .formatted(
                        collectionId,
                        sections.create(ownerId, collectionId, "Day 1").id());
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/collections/{collectionId}/sections/{sectionId}", "{\"title\": \"Day 2\"}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        UUID sectionId = UUID.fromString(address.substring(address.lastIndexOf('/') + 1));

        return jdbc.sql("SELECT CAST(s AS TEXT) FROM collection_sections s WHERE id = ?")
                .param(sectionId)
                .query(String.class)
                .optional();
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "PATCH /api/v1/collections/{collectionId}/sections/{sectionId}", Right.EDIT,
                "DELETE /api/v1/collections/{collectionId}/sections/{sectionId}", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, UUID.fromString(address.split("/")[4]));
    }
}
