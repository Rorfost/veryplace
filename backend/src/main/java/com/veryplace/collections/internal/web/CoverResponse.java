package com.veryplace.collections.internal.web;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * The cover of a collection: one of our patterns, or an own picture of the owner.
 *
 * @param pictureAddress the address of the picture. It changes with every new picture, so a browser can keep the old one
 */
record CoverResponse(
        @Schema(nullable = true) CoverPattern pattern,
        @Schema(nullable = true) String pictureAddress) {

    /** @param pictureKey opens the pictures of a visit. {@code null} for somebody with a login */
    static CoverResponse from(CollectionEntity collection, String pictureKey) {
        UUID pictureId = collection.getCoverPictureId();

        if (pictureId == null) {
            return collection.getCoverPattern() == null ? null : new CoverResponse(collection.getCoverPattern(), null);
        }

        String address = pictureKey == null
                ? "/api/v1/collections/%s/cover?v=%s".formatted(collection.getId(), pictureId)
                : "/api/v1/shared-pictures/%s/cover?v=%s".formatted(pictureKey, pictureId);

        return new CoverResponse(null, address);
    }
}
