package com.veryplace.files.internal.service;

import com.veryplace.access.Right;
import com.veryplace.collections.Covers;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.PartPictures;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The own picture on a collection. It is here and not in the module {@code collections}, because this module has pictures. */
@Service
@RequiredArgsConstructor
public class CollectionCovers {

    /** One page of public collections shows up to 20 of them. */
    private static final RateLimit PUBLIC_PER_HOUR = new RateLimit("public-cover", 3000, Duration.ofHours(1));

    private final Covers covers;
    private final PartPictures pictures;
    private final OpenCollections collections;
    private final SharedVisits visits;
    private final RateLimiter rateLimiter;

    /** Only for the owner. Takes seconds for a large picture, so do not call it inside a transaction. */
    public void change(UUID accountId, UUID collectionId, InputStream content) {
        collections.open(accountId, collectionId, Right.OWNER);

        pictures.save(
                accountId, accountId, content, pictureId -> covers.usePicture(accountId, collectionId, pictureId));
    }

    /** Do not call it inside a transaction, because the content comes from the storage. */
    public byte[] open(UUID accountId, UUID collectionId) {
        OpenCollection collection = collections.open(accountId, collectionId, Right.VIEW);

        return open(collection.ownerId(), covers.findPicture(collectionId), accountId);
    }

    /** For somebody who opened a link to the collection. */
    public byte[] openForVisitor(String pictureKey) {
        Visit visit = visits.checkPictures(pictureKey);

        if (visit.kind() != SharedItemKind.COLLECTION) {
            throw new PictureNotFoundException();
        }

        return open(visit.ownerId(), covers.findPicture(visit.contentId()), null);
    }

    /** For the preview in a chat. Chat apps ask from their own servers, and each of them asks for many people. */
    public byte[] openPublic(UUID pictureId, String address) {
        rateLimiter.check(PUBLIC_PER_HOUR, address);

        UUID ownerId = covers.findOwnerOfPublic(pictureId).orElseThrow(PictureNotFoundException::new);

        return open(ownerId, Optional.of(pictureId), null);
    }

    private byte[] open(UUID ownerId, Optional<UUID> pictureId, UUID viewerId) {
        return pictureId.flatMap(id -> pictures.open(ownerId, id, viewerId)).orElseThrow(PictureNotFoundException::new);
    }
}
