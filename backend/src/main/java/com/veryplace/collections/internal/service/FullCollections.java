package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.PlaceRepository.NewPlace;
import com.veryplace.collections.internal.persistence.SectionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Makes a collection with everything in it at once. */
@Component
@RequiredArgsConstructor
class FullCollections {

    private static final int MAX_NAME = 80;

    private final CollectionService collections;
    private final CollectionRepository allCollections;
    private final SectionRepository sections;
    private final PlaceRepository places;

    /**
     * Call it in a transaction.
     *
     * @param name gets a number when the user has a collection with this name already
     * @return the ID of the collection
     * @throws TooManyCollectionsException when the user cannot have one more
     */
    UUID create(UUID accountId, String name, String description, boolean hasSteps, List<Part> parts) {
        CollectionEntity collection = collections
                .create(accountId, findFreeName(accountId, name), description)
                .collection();

        if (hasSteps) {
            collection.useSteps(true);
        }

        List<NewPlace> newPlaces = new ArrayList<>();

        for (Part part : parts) {
            UUID sectionId = part.title() == null
                    ? null
                    : sections.add(collection.getId(), part.title()).id();

            part.things().forEach(thing -> newPlaces.add(new NewPlace(thing.kind(), thing.id(), sectionId)));
        }

        places.addAll(collection.getId(), newPlaces);

        return collection.getId();
    }

    /** Such as "Guide", and then "Guide (2)". */
    private String findFreeName(UUID accountId, String name) {
        Set<String> used = allCollections.findAllOf(accountId).stream()
                .map(collection -> collection.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        return IntStream.iterate(1, number -> number + 1)
                .mapToObj(number -> number == 1 ? name : withNumber(name, number))
                .filter(free -> !used.contains(free.toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow();
    }

    private static String withNumber(String name, int number) {
        String end = " (" + number + ")";

        // Never cuts a letter such as an emoji into two halves.
        int length = Math.min(name.codePointCount(0, name.length()), MAX_NAME - end.length());

        return name.substring(0, name.offsetByCodePoints(0, length)).strip() + end;
    }

    /** @param title the heading, or {@code null} for the things above the first one */
    record Part(String title, List<ThingReference> things) {}
}
