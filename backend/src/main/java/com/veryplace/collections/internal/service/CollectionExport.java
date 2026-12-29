package com.veryplace.collections.internal.service;

import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.Section;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** All collections with the names of their things. The things themselves are in the files of their own kinds. */
@Component
@RequiredArgsConstructor
class CollectionExport implements ExportPart {

    private final CollectionService collections;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "collections",
                collections.findAll(accountId).stream()
                        .map(summary ->
                                collections.find(accountId, summary.collection().getId()))
                        .map(ExportedCollection::from));
    }

    private record ExportedCollection(
            String name, String description, Instant createdAt, Instant changedAt, List<ExportedThing> things) {

        static ExportedCollection from(CollectionDetails details) {
            CollectionEntity collection = details.collection();
            Map<UUID, String> titles =
                    details.sections().stream().collect(Collectors.toMap(Section::id, Section::title));

            return new ExportedCollection(
                    collection.getName(),
                    collection.getDescription(),
                    collection.getCreatedAt(),
                    collection.getChangedAt(),
                    details.things().stream()
                            .map(placed -> ExportedThing.from(
                                    placed, titles.get(placed.place().sectionId())))
                            .toList());
        }
    }

    /**
     * @param section the heading above it. Empty at the start of a collection
     * @param url only for a bookmark, a short link and a shared text
     */
    private record ExportedThing(ThingKind kind, String name, String url, String section, boolean isPrivate) {

        static ExportedThing from(PlacedThing placed, String section) {
            Thing thing = placed.thing();

            return new ExportedThing(
                    thing.kind(),
                    thing.name(),
                    thing.url(),
                    section,
                    placed.place().isPrivate());
        }
    }
}
