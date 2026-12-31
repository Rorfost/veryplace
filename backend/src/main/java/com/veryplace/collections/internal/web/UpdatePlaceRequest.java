package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.PlaceChanges;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;
import java.util.UUID;

/**
 * A field that the request does not have stays the same.
 *
 * @param afterPlaceId moves the thing right behind this place, also into another section. {@code null} moves it to the start
 *     of its section
 * @param sectionId moves the thing to the end of this section. {@code null} moves it above the first heading
 * @param isPrivate true hides the thing from everyone who opens the link of the collection
 */
record UpdatePlaceRequest(
        @Schema(nullable = true) Optional<UUID> afterPlaceId,
        @Schema(nullable = true) Optional<UUID> sectionId,
        Boolean isPrivate) {

    PlaceChanges toChanges() {
        return new PlaceChanges(afterPlaceId, sectionId, isPrivate);
    }
}
