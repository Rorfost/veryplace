package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionSummary;
import java.util.List;

/** All collections of a user. There is no next page, because a user has at most a few hundred. */
record CollectionsResponse(List<CollectionPreviewResponse> items) {

    static CollectionsResponse from(List<CollectionSummary> collections) {
        return new CollectionsResponse(
                collections.stream().map(CollectionPreviewResponse::from).toList());
    }
}
