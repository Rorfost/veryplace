package com.veryplace.files.internal.service;

import com.veryplace.collections.CoverCopies;
import com.veryplace.collections.Covers;
import com.veryplace.files.PartPictures;
import com.veryplace.files.PictureUsers;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Keeps the pictures of covers. {@link CollectionCovers} is for people. */
@Component
@RequiredArgsConstructor
class StoredCovers implements PictureUsers, CoverCopies {

    private final PartPictures pictures;
    private final Covers covers;

    @Override
    public Set<UUID> findUsed(Collection<UUID> pictureIds) {
        return covers.findUsed(pictureIds);
    }

    @Override
    public Optional<UUID> copy(UUID ownerId, UUID pictureId, UUID accountId) {
        return Optional.ofNullable(
                pictures.copy(ownerId, List.of(pictureId), accountId).get(pictureId));
    }
}
