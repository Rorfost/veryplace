package com.veryplace.collections.internal.service;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.Covers;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.common.ApiException;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultCovers implements Covers {

    private final CollectionRepository collections;
    private final SharingService sharing;

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findPicture(UUID collectionId) {
        return collections.findOfAnybody(collectionId).map(CollectionEntity::getCoverPictureId);
    }

    @Override
    @Transactional
    public void usePicture(UUID ownerId, UUID collectionId, UUID pictureId) {
        collections
                .findAndLockByIdAndAccountId(collectionId, ownerId)
                .orElseThrow(CollectionNotFoundException::new)
                .coverWith(null, pictureId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerOfPublic(UUID pictureId) {
        return collections
                .findByCoverPictureId(pictureId)
                .filter(collection -> sharing.findAllLinksTo(collection.getAccountId(), collection.getId()).stream()
                        .filter(DefaultCovers::opensAtOnce)
                        .findFirst()
                        .filter(this::isStillOpen)
                        .isPresent())
                .map(CollectionEntity::getAccountId);
    }

    private static boolean opensAtOnce(SharedItem link) {
        return link.status() == SharedItemStatus.ACTIVE
                && !link.hasPassword()
                && link.maxOpens() == null
                && link.role() != LinkRole.COLLECT;
    }

    /** The account of the owner can be stopped too. */
    private boolean isStillOpen(SharedItem link) {
        try {
            sharing.checkStillOpen(link.id());

            return true;
        } catch (ApiException exception) {
            return false;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> findAllOf(UUID ownerId) {
        return collections.findAllOf(ownerId).stream()
                .filter(collection -> collection.getCoverPictureId() != null)
                .collect(Collectors.toMap(CollectionEntity::getCoverPictureId, CollectionEntity::getName));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findUsed(Collection<UUID> pictureIds) {
        return collections.findUsedCovers(pictureIds);
    }
}
