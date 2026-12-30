package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.CollectionPreview;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * For the preview of a link in a chat. Everybody who has the link can see it.
 *
 * @param coverPattern one of our patterns for the cover, such as "FAN". Empty without one
 * @param coverAddress the address of an own picture. Empty without one
 */
record LinkPreviewResponse(
        String name,
        @Schema(nullable = true) String coverPattern,
        @Schema(nullable = true) String coverAddress) {

    static LinkPreviewResponse from(CollectionPreview collection) {
        return new LinkPreviewResponse(
                collection.name(),
                collection.pattern(),
                collection.pictureId() == null ? null : "/api/v1/shared-covers/" + collection.pictureId());
    }
}
