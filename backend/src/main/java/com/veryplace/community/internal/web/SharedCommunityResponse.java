package com.veryplace.community.internal.web;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a visitor can do with the collection besides reading it.
 *
 * @param collection empty when the collection is not public. Then there are no thanks
 * @param isAuthorFollowed I follow the author. Always false without a login
 */
record SharedCommunityResponse(
        @Schema(nullable = true) PublicCollectionResponse collection, boolean isAuthorFollowed) {}
