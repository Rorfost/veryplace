package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.sharing.SharedWebsites;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What visitors of a shared collection do not get, although the owner did not keep it private. */
@Component
@RequiredArgsConstructor
class HiddenThings {

    private final AllThings things;
    private final SharedWebsites websites;

    /**
     * @param places in the order of the collection, without the private ones
     * @return the reason for each hidden place
     */
    Map<UUID, HiddenReason> find(UUID ownerId, List<Place> places) {
        Map<ThingReference, HiddenReason> reasons = things.findHidden(ownerId, AllThings.referencesOf(places));
        Map<UUID, HiddenReason> hidden = new HashMap<>();

        for (Place place : places) {
            HiddenReason reason = reasons.get(AllThings.referenceOf(place));

            if (reason != null) {
                hidden.put(place.id(), reason);
            }
        }

        // The first websites stay, so visitors do not see other ones each time.
        places.stream()
                .filter(place -> place.kind() == ThingKind.BOOKMARK && !hidden.containsKey(place.id()))
                .skip(websites.findMaxOf(ownerId))
                .forEach(place -> hidden.put(place.id(), HiddenReason.NEW_ACCOUNT));

        return hidden;
    }
}
