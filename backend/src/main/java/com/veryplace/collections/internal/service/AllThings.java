package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.NewThing;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.Things;
import com.veryplace.collections.internal.persistence.Place;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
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

    /** Things of one kind, in or outside of collections. In no order. Leaves out things in the trash. */
    List<Thing> find(UUID ownerId, ThingKind kind, Collection<UUID> thingIds) {
        return modules.get(kind).find(ownerId, thingIds);
    }

    /** See {@link Things#findOwner}. */
    Optional<UUID> findOwner(ThingKind kind, UUID thingId) {
        return modules.get(kind).findOwner(thingId);
    }

    /** In the order of the places. Leaves out things in the trash. */
    List<PlacedThing> find(UUID ownerId, List<Place> places) {
        return find(places, (module, ids) -> module.find(ownerId, ids));
    }

    /** The same, but only what a visitor of a shared collection may see of them. */
    List<PlacedThing> findForVisitors(UUID ownerId, List<Place> places) {
        return find(places, (module, ids) -> module.findForVisitors(ownerId, ids));
    }

    private List<PlacedThing> find(List<Place> places, BiFunction<Things, Collection<UUID>, List<Thing>> findInModule) {

        Map<ThingReference, Thing> found = findByReference(referencesOf(places), findInModule);

        return places.stream()
                .filter(place -> found.containsKey(referenceOf(place)))
                .map(place -> new PlacedThing(place, found.get(referenceOf(place))))
                .toList();
    }

    private Map<ThingReference, Thing> findByReference(
            Collection<ThingReference> things, BiFunction<Things, Collection<UUID>, List<Thing>> findInModule) {

        return idsOfEachKind(things).entrySet().stream()
                .flatMap(ids -> findInModule.apply(modules.get(ids.getKey()), ids.getValue()).stream())
                .collect(Collectors.toMap(thing -> new ThingReference(thing.kind(), thing.id()), Function.identity()));
    }

    /** Why visitors do not get a thing. Things that they get are missing. */
    Map<ThingReference, HiddenReason> findHidden(UUID ownerId, Collection<ThingReference> things) {
        Map<ThingReference, HiddenReason> hidden = new HashMap<>();

        idsOfEachKind(things)
                .forEach((kind, ids) -> modules.get(kind)
                        .findHidden(ownerId, ids)
                        .forEach((id, reason) -> hidden.put(new ThingReference(kind, id), reason)));

        return hidden;
    }

    /** The places whose thing exists and is not in the trash. */
    List<Place> findUsed(UUID ownerId, List<Place> places) {
        Set<ThingReference> existing = findExisting(ownerId, referencesOf(places));

        return places.stream()
                .filter(place -> existing.contains(referenceOf(place)))
                .toList();
    }

    /** Leaves out things in the trash. */
    Map<ThingReference, Thing> findByReference(UUID ownerId, Collection<ThingReference> things) {
        return findByReference(things, (module, ids) -> module.find(ownerId, ids));
    }

    /** See {@link Things#copy}. */
    void copy(UUID accountId, ThingReference thing, UUID ownerId, Consumer<UUID> afterCopy) {
        modules.get(thing.kind()).copy(accountId, thing.id(), ownerId, afterCopy);
    }

    /**
     * See {@link Things#save}. A short link becomes a bookmark, and a shared text becomes a note.
     *
     * @param things the order counts when there is not enough space for all files
     * @return the copy of each thing. A thing without a copy is missing
     */
    Map<ThingReference, ThingReference> save(UUID ownerId, Collection<ThingReference> things, UUID accountId) {
        Map<ThingReference, ThingReference> copies = new HashMap<>();

        idsOfEachKind(things).forEach((kind, ids) -> {
            modules.get(kind)
                    .save(ownerId, ids, accountId)
                    .forEach(
                            (id, copyId) -> copies.put(new ThingReference(kind, id), new ThingReference(kind, copyId)));
            modules.get(kind)
                    .describeForSaving(ownerId, ids)
                    .forEach((id, thing) -> copies.put(new ThingReference(kind, id), make(accountId, thing)));
        });

        return copies;
    }

    /** See {@link Things#make}. */
    ThingReference make(UUID accountId, NewThing thing) {
        return new ThingReference(thing.kind(), modules.get(thing.kind()).make(accountId, thing));
    }

    /** See {@link Things#finish}. */
    void finish(UUID ownerId, ThingReference thing, boolean isDone) {
        modules.get(thing.kind()).finish(ownerId, thing.id(), isDone);
    }

    void moveToTrash(UUID ownerId, Collection<ThingReference> things) {
        idsOfEachKind(things).forEach((kind, ids) -> modules.get(kind).moveToTrash(ownerId, ids));
    }

    Set<ThingReference> findExisting(UUID ownerId, Collection<ThingReference> things) {
        return idsOfEachKind(things).entrySet().stream()
                .flatMap(entry -> modules.get(entry.getKey()).findExisting(ownerId, entry.getValue()).stream()
                        .map(id -> new ThingReference(entry.getKey(), id)))
                .collect(Collectors.toSet());
    }

    private static Map<ThingKind, List<UUID>> idsOfEachKind(Collection<ThingReference> things) {
        return things.stream()
                .collect(Collectors.groupingBy(
                        ThingReference::kind, Collectors.mapping(ThingReference::id, Collectors.toList())));
    }

    static List<ThingReference> referencesOf(List<Place> places) {
        return places.stream().map(AllThings::referenceOf).toList();
    }

    static ThingReference referenceOf(Place place) {
        return new ThingReference(place.kind(), place.thingId());
    }
}
