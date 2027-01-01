package com.veryplace.community.internal.service;

import com.veryplace.collections.PublicCollections;
import com.veryplace.collections.PublicCollections.State;
import com.veryplace.community.internal.persistence.ReactionRepository;
import com.veryplace.community.internal.service.Publication.Missing;
import com.veryplace.profiles.PublicPeople;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The owner decides for each collection if everybody can find it. */
@Service
@RequiredArgsConstructor
public class PublicationService {

    private final PublicCollections collections;
    private final PublicPeople people;
    private final ReactionRepository reactions;

    @Transactional(readOnly = true)
    public Publication find(UUID accountId, UUID collectionId) {
        State state = collections.findState(accountId, collectionId);
        List<Missing> missing = new ArrayList<>();

        if (!people.findAll(List.of(accountId)).containsKey(accountId)) {
            missing.add(Missing.PROFILE);
        }

        if (!state.isForEverybody()) {
            missing.add(Missing.LINK);
        }

        return new Publication(
                state.isPublished(),
                missing,
                reactions.count(List.of(collectionId)).get(collectionId));
    }

    @Transactional
    public Publication publish(UUID accountId, UUID collectionId) {
        if (!find(accountId, collectionId).missing().isEmpty()) {
            throw new CannotPublishYetException();
        }

        collections.publish(accountId, collectionId);

        return find(accountId, collectionId);
    }

    /** The thanks and the numbers stay, for the case that the owner publishes it again. */
    @Transactional
    public Publication withdraw(UUID accountId, UUID collectionId) {
        collections.withdraw(accountId, collectionId);

        return find(accountId, collectionId);
    }
}
