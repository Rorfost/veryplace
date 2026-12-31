package com.veryplace.collections.internal.web;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.WaitingFile;
import com.veryplace.collections.internal.persistence.WaitingThing;
import com.veryplace.collections.internal.service.CollectingPage;
import com.veryplace.collections.internal.web.SharedCollectionResponse.OwnerResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A collection that only collects, for somebody who opened its link.
 *
 * @param owner empty when the owner wants to stay unknown
 * @param needsLogin true when only people with an account can add something
 * @param isLoggedIn false for somebody who must write a name
 * @param maxThings how many things one person can add
 * @param left how many more I can add
 * @param showsThings false when nobody sees what others added
 * @param things what is in the collection, only the names. Empty as long as the owner does not show it
 * @param mine what I sent before, the newest first
 */
record CollectingPageResponse(
        String name,
        @Schema(nullable = true) String description,
        @Schema(nullable = true) OwnerResponse owner,
        boolean needsLogin,
        boolean isLoggedIn,
        int maxThings,
        int left,
        boolean showsThings,
        List<NameResponse> things,
        List<SentThingResponse> mine) {

    static CollectingPageResponse from(CollectingPage page, boolean isLoggedIn) {
        return new CollectingPageResponse(
                page.collection().getName(),
                page.collection().getDescription(),
                OwnerResponse.from(page.owner()),
                page.rules().needsLogin(),
                isLoggedIn,
                page.rules().maxThings(),
                page.left(),
                page.rules().showsThings(),
                page.things().stream()
                        .map(placed -> new NameResponse(
                                placed.thing().kind(), placed.thing().name()))
                        .toList(),
                page.own().things().stream()
                        .map(thing -> SentThingResponse.from(
                                thing,
                                thing.fileId() == null
                                        ? null
                                        : page.own().files().get(thing.fileId())))
                        .toList());
    }

    /** @param name empty for a thing without a name */
    record NameResponse(
            ThingKind kind, @Schema(nullable = true) String name) {}

    /**
     * @param title empty when I wrote none
     * @param text the note. Empty after the owner kept it
     * @param isKept the owner kept it, so I cannot take it back any more
     */
    record SentThingResponse(
            UUID id,
            ThingKind kind,
            @Schema(nullable = true) String title,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) String url,
            @Schema(nullable = true) SentFileResponse file,
            Instant addedAt,
            boolean isKept) {

        static SentThingResponse from(WaitingThing thing, WaitingFile file) {
            return new SentThingResponse(
                    thing.id(),
                    thing.kind(),
                    thing.title(),
                    thing.text(),
                    thing.url(),
                    SentFileResponse.from(file),
                    thing.addedAt(),
                    thing.isKept());
        }
    }
}
