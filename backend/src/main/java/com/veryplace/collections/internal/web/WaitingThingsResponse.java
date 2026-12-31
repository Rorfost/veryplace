package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.WaitingThings;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** @param things the oldest is first */
record WaitingThingsResponse(List<WaitingThingResponse> things) {

    static WaitingThingsResponse from(WaitingThings waiting, Map<UUID, Person> people) {
        return new WaitingThingsResponse(waiting.things().stream()
                .map(thing -> new WaitingThingResponse(
                        thing.id(),
                        thing.kind(),
                        thing.title(),
                        thing.text(),
                        thing.url(),
                        SentFileResponse.from(
                                thing.fileId() == null ? null : waiting.files().get(thing.fileId())),
                        thing.personId() == null ? null : people.get(thing.personId()),
                        thing.personName(),
                        thing.addedAt()))
                .toList());
    }

    /**
     * Something that somebody sent for my collection.
     *
     * @param kind NOTE, FILE or BOOKMARK
     * @param title empty when the person wrote none
     * @param person who sent it. Empty for somebody without an account, and for somebody who left VeryPlace
     * @param personName what somebody without an account typed. Everybody can type every name
     */
    record WaitingThingResponse(
            UUID id,
            ThingKind kind,
            @Schema(nullable = true) String title,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) String url,
            @Schema(nullable = true) SentFileResponse file,
            @Schema(nullable = true) Person person,
            @Schema(nullable = true) String personName,
            Instant addedAt) {}
}
