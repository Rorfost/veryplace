package com.veryplace.collections.internal.web;

import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionLook;
import com.veryplace.collections.internal.service.PlacedThing;
import com.veryplace.collections.internal.service.SharedCollection;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A shared collection for a visitor, as it is now. Private and hidden things are not here, and nothing says that there are
 * more.
 *
 * @param description plain text. Empty when there is nothing more to say
 * @param owner who shares it. Empty when this person does not want to show it
 * @param hasSteps the visitor can tick off the things. Nobody else sees the ticks
 * @param look how the things look
 * @param cover empty without one
 * @param previewsAddress put the ID of a file behind it for a small picture of it
 * @param sections the headings, in their order. One without anything for visitors is not here
 * @param things first the ones without a section, then the ones of each section
 * @param canEdit true when the visitor can edit with an own account, with "/joined-things"
 * @param canSaveCopy the visitor can save an own copy, with "/saved-copies/from-link"
 * @param isFollowing the visitor gets an email when something is new. Always false without a login
 * @param tickedPlaceIds what the visitor ticked off. Empty without a login, because then the browser remembers it
 */
record SharedCollectionResponse(
        String name,
        @Schema(nullable = true) String description,
        Instant changedAt,
        @Schema(nullable = true) OwnerResponse owner,
        boolean hasSteps,
        CollectionLook look,
        @Schema(nullable = true) CoverResponse cover,
        String previewsAddress,
        List<SectionResponse> sections,
        List<SharedThingResponse> things,
        boolean canEdit,
        boolean canSaveCopy,
        boolean isFollowing,
        @Schema(nullable = true) List<UUID> tickedPlaceIds) {

    static SharedCollectionResponse from(SharedCollection shared) {
        CollectionEntity collection = shared.collection();

        return new SharedCollectionResponse(
                collection.getName(),
                collection.getDescription(),
                collection.getChangedAt(),
                OwnerResponse.from(shared.owner()),
                collection.isHasSteps(),
                collection.getLook(),
                CoverResponse.from(collection, shared.pictureKey()),
                "/api/v1/shared-pictures/%s/files/".formatted(shared.pictureKey()),
                shared.sections().stream().map(SectionResponse::from).toList(),
                shared.things().stream().map(SharedThingResponse::from).toList(),
                shared.canEdit(),
                shared.canSaveCopy(),
                shared.isFollowing(),
                shared.tickedPlaces() == null ? null : List.copyOf(shared.tickedPlaces()));
    }

    /** @param username empty for somebody who did not choose one yet */
    record OwnerResponse(
            String name, @Schema(nullable = true) String username) {

        static OwnerResponse from(SharedCollection.Owner owner) {
            return owner == null ? null : new OwnerResponse(owner.name(), owner.username());
        }
    }

    /**
     * @param sectionId the section that it is in. Empty for a thing above the first heading
     * @param name the title, or the first words of a note. Empty for an empty note, and for a link with a password
     * @param text more about it. For a note only the start, and for a task everything
     * @param url the website of a bookmark, or the address of a short link or a shared text
     * @param newsAt the last time that it was new here or changed. The browser knows when the visitor was here
     */
    record SharedThingResponse(
            UUID placeId,
            @Schema(nullable = true) UUID sectionId,
            ThingKind kind,
            UUID id,
            @Schema(nullable = true) String name,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) String url,
            @Schema(nullable = true) FileInfoResponse file,
            @Schema(nullable = true) TaskInfoResponse task,
            Instant newsAt) {

        static SharedThingResponse from(PlacedThing placed) {
            Thing thing = placed.thing();

            return new SharedThingResponse(
                    placed.place().id(),
                    placed.place().sectionId(),
                    thing.kind(),
                    thing.id(),
                    thing.name(),
                    thing.text(),
                    thing.url(),
                    FileInfoResponse.from(thing.file()),
                    TaskInfoResponse.from(thing.task()),
                    placed.place().newsAt());
        }
    }
}
