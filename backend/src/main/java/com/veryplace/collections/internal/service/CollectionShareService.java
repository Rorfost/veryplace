package com.veryplace.collections.internal.service;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.CollectionPreview;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedCollections;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The links that owners make for their collections. {@link SharingService} has all rules, so a collection works like a note.
 *
 * <p>The link of a collection and the links of the things in it do not know each other.
 */
@Service
@RequiredArgsConstructor
public class CollectionShareService implements SharedCollections {

    private final CollectionRepository collections;
    private final SharingService sharing;
    private final FrontendProperties frontend;

    /** @param name the end of the link. {@code null} gives a link with only a code */
    @Transactional
    public ShareLink share(UUID accountId, UUID collectionId, String name, AccessRules rules) {
        // The lock makes sure that two clicks at the same moment do not make two links.
        collections.findAndLockByIdAndAccountId(collectionId, accountId).orElseThrow(CollectionNotFoundException::new);

        if (findLink(accountId, collectionId).isPresent()) {
            throw new CollectionAlreadySharedException();
        }

        return describe(sharing.share(accountId, SharedItemKind.COLLECTION, collectionId, name, rules));
    }

    @Transactional
    public ShareLink change(UUID accountId, UUID collectionId, RuleChanges changes) {
        return describe(sharing.change(accountId, findLinkId(accountId, collectionId), changes));
    }

    /** Deletes the link and its numbers. The collection stays, and is private again when it has no other link. */
    @Transactional
    public void stop(UUID accountId, UUID collectionId) {
        sharing.delete(accountId, findLinkId(accountId, collectionId));
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse findAnalytics(UUID accountId, UUID collectionId, int days, ZoneId timeZone) {
        return sharing.findAnalytics(accountId, findLinkId(accountId, collectionId), days, timeZone);
    }

    /** The link with the code. It stays the same when the user changes the name. */
    @Transactional(readOnly = true)
    public String findCodeUrl(UUID accountId, UUID collectionId) {
        SharedItem item = sharing.find(accountId, findLinkId(accountId, collectionId));

        return frontend.addressOf(item.codePath());
    }

    /** Which of these collections other people can open now. */
    Set<UUID> findShared(UUID accountId, Collection<UUID> collectionIds) {
        return sharing.findOpenAmong(accountId, collectionIds);
    }

    Optional<ShareLink> findLink(UUID accountId, UUID collectionId) {
        return Optional.ofNullable(
                        sharing.findLinksTo(accountId, List.of(collectionId)).get(collectionId))
                .map(this::describe);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CollectionPreview> find(UUID ownerId, UUID collectionId) {
        return collections
                .findByIdAndAccountId(collectionId, ownerId)
                .map(collection -> new CollectionPreview(
                        collection.getName(),
                        collection.getCoverPattern() == null
                                ? null
                                : collection.getCoverPattern().name(),
                        collection.getCoverPictureId()));
    }

    private ShareLink describe(SharedItem item) {
        return new ShareLink(item, frontend.addressOf(item.path()));
    }

    private UUID findLinkId(UUID accountId, UUID collectionId) {
        // A collection in the trash is gone for its owner too, until it is restored.
        CollectionEntity collection =
                collections.findByIdAndAccountId(collectionId, accountId).orElseThrow(CollectionNotFoundException::new);

        return findLink(accountId, collection.getId())
                .map(link -> link.item().id())
                .orElseThrow(CollectionNotSharedException::new);
    }
}
