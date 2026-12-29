package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.service.CollectionDetails;
import com.veryplace.sharing.ShareResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A collection of the user who is logged in, with everything in it.
 *
 * @param description plain text. Empty when there is nothing more to say
 * @param changedAt the last change of the name, the description or the things in it
 * @param showsOwner visitors see the name of the owner
 * @param hasSteps everybody can tick off the things. Each person sees only the own ticks
 * @param share the link to the collection. Empty when it has none
 * @param sections the headings, in the order of the user
 * @param things in the order of the user: first the ones without a section, then the ones of each section. Things in the
 *     trash are not here
 * @param tickedPlaceIds the things that the owner ticked off. Empty without steps
 */
record CollectionResponse(
        UUID id,
        String name,
        @Schema(nullable = true) String description,
        Instant createdAt,
        Instant changedAt,
        boolean showsOwner,
        boolean hasSteps,
        @Schema(nullable = true) ShareResponse share,
        List<SectionResponse> sections,
        List<ThingResponse> things,
        List<UUID> tickedPlaceIds) {

    static CollectionResponse from(CollectionDetails details) {
        CollectionEntity collection = details.collection();

        return new CollectionResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.getCreatedAt(),
                collection.getChangedAt(),
                collection.isShowsOwner(),
                collection.isHasSteps(),
                ShareResponse.from(details.share()),
                details.sections().stream().map(SectionResponse::from).toList(),
                details.things().stream()
                        .map(placed -> ThingResponse.from(
                                placed, details.hidden().get(placed.place().id())))
                        .toList(),
                List.copyOf(details.tickedPlaces()));
    }
}
