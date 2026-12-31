package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.Taking;
import com.veryplace.collections.internal.persistence.WorkPlace;
import com.veryplace.collections.internal.persistence.WorkRepository;
import com.veryplace.collections.internal.persistence.WorkRules;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Makes a collection out of a {@link ReadyStart}. After that, it is a normal collection. */
@Service
@RequiredArgsConstructor
public class ReadyStartService {

    private final AllThings things;
    private final FullCollections fullCollections;
    private final PlaceService places;
    private final WorkRepository work;

    /** Returns the ID of the new collection. */
    @Transactional
    public UUID use(UUID accountId, ReadyStart start) {
        Map<ThingReference, Integer> peopleFor = new HashMap<>();
        List<FullCollections.Part> parts = start.getParts().stream()
                .map(part -> new FullCollections.Part(
                        part.title(),
                        part.things().stream()
                                .map(entry -> {
                                    ThingReference made = things.make(accountId, entry.thing());
                                    peopleFor.put(made, entry.places());

                                    return made;
                                })
                                .toList()))
                .toList();

        UUID collectionId = fullCollections.create(accountId, start.getTitle(), start.getDescription(), false, parts);

        if (start.getTaking() != Taking.OFF) {
            letPeopleTake(accountId, collectionId, start.getTaking(), peopleFor);
        }

        return collectionId;
    }

    private void letPeopleTake(
            UUID accountId, UUID collectionId, Taking taking, Map<ThingReference, Integer> peopleFor) {
        work.saveRules(collectionId, new WorkRules(taking, false, false));

        peopleFor.forEach((thing, people) -> {
            if (people > 1) {
                UUID placeId = places.findPlacesOf(accountId, thing.kind(), thing.id())
                        .getFirst()
                        .id();
                work.savePlace(collectionId, new WorkPlace(placeId, people, null));
            }
        });
    }
}
