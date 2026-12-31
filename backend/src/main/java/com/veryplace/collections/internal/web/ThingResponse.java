package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.service.PlacedThing;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One thing in a collection, for its owner and for the people who can open it.
 *
 * @param placeId the place in this collection. The same thing has another one in every collection
 * @param sectionId the section that it is in. Empty for a thing above the first heading
 * @param id the ID of the thing itself, such as the ID of a note
 * @param name the title, or the first words of a note. Empty for an empty note
 * @param text more about it, or the start of a long text
 * @param url the website of a bookmark, or the address of a short link or a shared text
 * @param file only for a file
 * @param task only for a task
 * @param isPrivate only the owner sees it, also when the collection has a link
 * @param hiddenBecause why visitors do not get it, although it is not private. Empty when nobody else can open the collection
 * @param addedBy who put it into the collection. Empty for the owner
 * @param addedByName the name of somebody without an account, who sent it with a link
 * @param newsAt the last time that it was new here or changed. Empty when I did it
 */
record ThingResponse(
        UUID placeId,
        @Schema(nullable = true) UUID sectionId,
        ThingKind kind,
        UUID id,
        @Schema(nullable = true) String name,
        @Schema(nullable = true) String text,
        @Schema(nullable = true) String url,
        @Schema(nullable = true) FileInfoResponse file,
        @Schema(nullable = true) TaskInfoResponse task,
        boolean isPrivate,
        @Schema(nullable = true) HiddenReason hiddenBecause,
        @Schema(nullable = true) PersonHereResponse addedBy,
        @Schema(nullable = true) String addedByName,
        @Schema(nullable = true) Instant newsAt) {

    /** @param hiddenBecause {@code null} when visitors get it */
    static ThingResponse from(PlacedThing placed, HiddenReason hiddenBecause, UUID myId, Map<UUID, Person> people) {
        Place place = placed.place();
        Thing thing = placed.thing();

        return new ThingResponse(
                place.id(),
                place.sectionId(),
                thing.kind(),
                thing.id(),
                thing.name(),
                thing.text(),
                thing.url(),
                FileInfoResponse.from(thing.file()),
                TaskInfoResponse.from(thing.task()),
                place.isPrivate(),
                hiddenBecause,
                place.addedBy() == null ? null : PersonHereResponse.from(place.addedBy(), myId, people),
                place.addedByName(),
                newsFor(myId, place));
    }

    private static Instant newsFor(UUID myId, Place place) {
        return myId.equals(place.newsBy()) ? null : place.newsAt();
    }
}
