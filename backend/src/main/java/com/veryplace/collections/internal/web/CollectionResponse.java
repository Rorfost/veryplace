package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.service.CollectionDetails;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A collection of the user who is logged in, with everything in it.
 *
 * @param description plain text. Empty when there is nothing more to say
 * @param changedAt the last change of the name, the description or the things in it
 * @param things in the order of the user. Things in the trash are not here
 */
record CollectionResponse(
        UUID id,
        String name,
        @Schema(nullable = true) String description,
        Instant createdAt,
        Instant changedAt,
        List<ThingResponse> things) {

    static CollectionResponse from(CollectionDetails details) {
        CollectionEntity collection = details.collection();

        return new CollectionResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.getCreatedAt(),
                collection.getChangedAt(),
                details.things().stream().map(ThingResponse::from).toList());
    }
}
