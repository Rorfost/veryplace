package com.veryplace.community.internal.service;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.CollectionSaved;
import com.veryplace.community.internal.persistence.ReactionRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** People say thank you for a public collection, and we count who saves a copy. */
@Service
@RequiredArgsConstructor
public class ReactionService {

    private final DiscoverService discover;
    private final ReactionRepository reactions;

    /** Does nothing for the own collection, and for somebody who said it already. */
    @Transactional
    public void thank(UUID accountId, UUID collectionId) {
        ShownCollection shown = discover.findOne(collectionId, accountId).orElseThrow(CollectionNotFoundException::new);

        if (!shown.isMine()) {
            reactions.addThanks(collectionId, accountId);
        }
    }

    /** Works also when the collection is not public anymore. */
    @Transactional
    public void takeBack(UUID accountId, UUID collectionId) {
        reactions.removeThanks(collectionId, accountId);
    }

    @EventListener
    void count(CollectionSaved event) {
        reactions.addSave(event.collectionId(), event.accountId());
    }
}
