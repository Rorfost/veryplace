package com.veryplace.collections.internal.web;

import com.veryplace.access.MyAccess;
import com.veryplace.account.Person;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionLook;
import com.veryplace.collections.internal.service.CollectionDetails;
import com.veryplace.sharing.ShareResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A collection of the user who is logged in, or one that somebody shared, with everything in it.
 *
 * @param access what the user may do with it. Only the owner sees the link, private things and the ones that others do not
 *     get
 * @param description plain text. Empty when there is nothing more to say
 * @param changedAt the last change of the name, the description or the things in it
 * @param showsOwner visitors see the name of the owner
 * @param hasSteps everybody can tick off the things. Each person sees only the own ticks
 * @param look how the things look for everybody
 * @param cover empty without one
 * @param share the link to the collection. Empty when it has none
 * @param sections the headings, in the order of the user
 * @param things in the order of the user: first the ones without a section, then the ones of each section. Things in the
 *     trash are not here
 * @param tickedPlaceIds the things that the user ticked off. Empty without steps
 * @param waiting how many things people sent that wait for me. Always 0 when I am not the owner
 * @param followers how many people get an email when something is new. Always 0 when I am not the owner
 * @param isFollowing I get such an email. Always false for the owner
 */
record CollectionResponse(
        UUID id,
        MyAccess access,
        String name,
        @Schema(nullable = true) String description,
        Instant createdAt,
        Instant changedAt,
        boolean showsOwner,
        boolean hasSteps,
        CollectionLook look,
        @Schema(nullable = true) CoverResponse cover,
        @Schema(nullable = true) ShareResponse share,
        List<SectionResponse> sections,
        List<ThingResponse> things,
        List<UUID> tickedPlaceIds,
        int waiting,
        int followers,
        boolean isFollowing) {

    /** @param people who added something. Somebody who left is missing */
    static CollectionResponse from(
            CollectionDetails details, MyAccess access, UUID accountId, Map<UUID, Person> people, int waiting) {

        CollectionEntity collection = details.collection();

        return new CollectionResponse(
                collection.getId(),
                access,
                collection.getName(),
                collection.getDescription(),
                collection.getCreatedAt(),
                collection.getChangedAt(),
                collection.isShowsOwner(),
                collection.isHasSteps(),
                collection.getLook(),
                CoverResponse.from(collection, null),
                ShareResponse.from(details.share()),
                details.sections().stream().map(SectionResponse::from).toList(),
                details.things().stream()
                        .map(placed -> ThingResponse.from(
                                placed, details.hidden().get(placed.place().id()), accountId, people))
                        .toList(),
                List.copyOf(details.tickedPlaces()),
                waiting,
                details.followers(),
                details.isFollowing());
    }
}
