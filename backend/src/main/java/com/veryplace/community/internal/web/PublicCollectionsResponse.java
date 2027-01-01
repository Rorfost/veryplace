package com.veryplace.community.internal.web;

import com.veryplace.community.internal.service.DiscoverPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page. A page can have fewer collections */
record PublicCollectionsResponse(
        List<PublicCollectionResponse> collections,
        @Schema(nullable = true) UUID nextCursor) {

    static PublicCollectionsResponse from(DiscoverPage page) {
        return new PublicCollectionsResponse(
                page.collections().stream().map(PublicCollectionResponse::from).toList(), page.nextCursor());
    }
}
