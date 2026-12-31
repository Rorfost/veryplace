package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.TickRepository;
import com.veryplace.sharing.SharedVisits;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The own progress of a person in a collection with steps. It is not the same as "done" of a task, which counts for
 * everybody. The owner of the collection never sees the progress of somebody else.
 */
@Service
@RequiredArgsConstructor
public class StepService {

    private final CollectionRepository collections;
    private final TickRepository ticks;
    private final SharedVisits visits;
    private final AccessService access;

    @Transactional
    public void tickMine(UUID accountId, UUID collectionId, List<UUID> placeIds, boolean isTicked) {
        access.open(accountId, collections.findOfAnybody(collectionId), Right.VIEW)
                .orElseThrow(CollectionNotFoundException::new);

        tick(collectionId, accountId, placeIds, isTicked);
    }

    /** For somebody who has an account and opened a shared collection. Without an account, the browser remembers it. */
    public void tickAsVisitor(UUID accountId, String visitKey, List<UUID> placeIds, boolean isTicked) {
        tick(visits.check(visitKey).contentId(), accountId, placeIds, isTicked);
    }

    private void tick(UUID collectionId, UUID accountId, List<UUID> placeIds, boolean isTicked) {
        if (isTicked) {
            ticks.add(collectionId, accountId, placeIds);
        } else {
            ticks.remove(collectionId, accountId, placeIds);
        }
    }
}
