package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.sharing.SharedWebsites;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What everybody but the owner sees in a collection. It is the same with a link and in the list of people. */
@Component
@RequiredArgsConstructor
class ThingsForOthers {

    private final PlaceRepository places;
    private final AllThings things;
    private final HiddenThings hiddenThings;
    private final SharedWebsites websites;

    /** In the order of the collection. Without private things, and without the ones that VeryPlace stopped. */
    List<PlacedThing> find(UUID ownerId, UUID collectionId) {
        List<Place> shared = places.findIn(collectionId).stream()
                .filter(place -> !place.isPrivate())
                .toList();

        List<PlacedThing> found = things.findForVisitors(ownerId, shared);

        websites.checkAgain(found.stream()
                .filter(placed -> placed.thing().kind() == ThingKind.BOOKMARK)
                .map(placed -> placed.thing().url())
                .toList());

        Map<UUID, HiddenReason> hidden = hiddenThings.find(
                ownerId, found.stream().map(PlacedThing::place).toList());

        return found.stream()
                .filter(placed -> !hidden.containsKey(placed.place().id()))
                .toList();
    }
}
