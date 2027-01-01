package com.veryplace.collections.internal.service;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.PublicCollection;
import com.veryplace.collections.PublicCollections;
import com.veryplace.collections.TooManyPublicCollectionsException;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.PublishedCollection;
import com.veryplace.collections.internal.persistence.PublishedRepository;
import com.veryplace.search.SearchWords;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultPublicCollections implements PublicCollections {

    private final CollectionRepository collections;
    private final PublishedRepository published;
    private final SharingService sharing;

    @Override
    @Transactional(readOnly = true)
    public State findState(UUID ownerId, UUID collectionId) {
        if (collections.findByIdAndAccountId(collectionId, ownerId).isEmpty()) {
            throw new CollectionNotFoundException();
        }

        return new State(
                published.isPublished(collectionId),
                sharing.findPathsForEverybody(List.of(collectionId)).containsKey(collectionId));
    }

    @Override
    @Transactional
    public void publish(UUID ownerId, UUID collectionId) {
        lock(ownerId, collectionId);

        if (published.isPublished(collectionId)) {
            return;
        }

        if (published.countOf(ownerId) >= MAX) {
            throw new TooManyPublicCollectionsException();
        }

        published.publish(collectionId);
    }

    @Override
    @Transactional
    public void withdraw(UUID ownerId, UUID collectionId) {
        lock(ownerId, collectionId);
        published.withdraw(collectionId);
    }

    private void lock(UUID ownerId, UUID collectionId) {
        collections.findAndLockByIdAndAccountId(collectionId, ownerId).orElseThrow(CollectionNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicCollection> findNewest(Filter filter, UUID after, int max) {
        SearchWords words = filter.search() == null ? null : SearchWords.of(filter.search());

        // Only signs, such as "?!". No collection has such words.
        if (words != null && words.isEmpty()) {
            return List.of();
        }

        return describe(published.findNewest(
                words == null ? null : words.toQuery(), filter.namedOwner(), filter.owners(), after, max));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicCollection> findAmong(Collection<UUID> collectionIds) {
        return describe(published.findAmong(collectionIds));
    }

    private List<PublicCollection> describe(List<PublishedCollection> found) {
        Map<UUID, String> paths = sharing.findPathsForEverybody(
                found.stream().map(PublishedCollection::id).toList());

        return found.stream()
                .map(each -> new PublicCollection(
                        each.id(),
                        each.accountId(),
                        each.name(),
                        each.description(),
                        each.coverPattern(),
                        each.coverPictureId(),
                        each.publishedAt(),
                        each.things(),
                        paths.get(each.id())))
                .toList();
    }
}
