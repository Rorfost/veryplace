package com.veryplace.collections.internal.service;

import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.Things;
import com.veryplace.collections.internal.persistence.Place;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Asks every module for its own things. Each question goes to a module once, and never once for each thing. */
@Component
class AllThings {

    private final Map<ThingKind, Things> modules;

    AllThings(List<Things> modules) {
        this.modules = modules.stream().collect(Collectors.toMap(Things::kind, Function.identity()));
    }

    /** In the order of the places. Leaves out things in the trash. */
    List<PlacedThing> find(UUID ownerId, List<Place> places) {
        Map<ThingReference, Thing> found = idsOfEachKind(places).entrySet().stream()
                .flatMap(ids -> modules.get(ids.getKey()).find(ownerId, ids.getValue()).stream())
                .collect(Collectors.toMap(thing -> new ThingReference(thing.kind(), thing.id()), Function.identity()));

        return places.stream()
                .filter(place -> found.containsKey(referenceOf(place)))
                .map(place -> new PlacedThing(place.id(), found.get(referenceOf(place))))
                .toList();
    }

    /** The places whose thing exists and is not in the trash. */
    List<Place> findUsed(UUID ownerId, List<Place> places) {
        Set<ThingReference> existing = findExisting(
                ownerId, places.stream().map(AllThings::referenceOf).toList());

        return places.stream()
                .filter(place -> existing.contains(referenceOf(place)))
                .toList();
    }

    Set<ThingReference> findExisting(UUID ownerId, Collection<ThingReference> things) {
        Map<ThingKind, List<UUID>> ids = things.stream()
                .collect(Collectors.groupingBy(
                        ThingReference::kind, Collectors.mapping(ThingReference::id, Collectors.toList())));

        return ids.entrySet().stream()
                .flatMap(entry -> modules.get(entry.getKey()).findExisting(ownerId, entry.getValue()).stream()
                        .map(id -> new ThingReference(entry.getKey(), id)))
                .collect(Collectors.toSet());
    }

    private static Map<ThingKind, List<UUID>> idsOfEachKind(List<Place> places) {
        return places.stream()
                .collect(Collectors.groupingBy(Place::kind, Collectors.mapping(Place::thingId, Collectors.toList())));
    }

    private static ThingReference referenceOf(Place place) {
        return new ThingReference(place.kind(), place.thingId());
    }
}
