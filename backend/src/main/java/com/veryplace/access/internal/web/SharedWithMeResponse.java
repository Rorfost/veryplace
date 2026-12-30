package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.SharedWithMe;
import com.veryplace.access.internal.service.SharedWithMe.SharedThing;
import com.veryplace.account.Person;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record SharedWithMeResponse(
        List<ThingOfSomebody> items,
        @Schema(nullable = true) UUID nextCursor) {

    static SharedWithMeResponse from(SharedWithMe page) {
        return new SharedWithMeResponse(
                page.things().stream().map(ThingOfSomebody::from).toList(), page.next());
    }

    /**
     * @param id only for this place in my list
     * @param itemId the ID of the thing
     * @param name empty for a note without words
     * @param isNew true until I open it
     */
    record ThingOfSomebody(
            UUID id,
            AccessKind kind,
            UUID itemId,
            String name,
            Person owner,
            Right right,
            boolean isNew,
            Instant sharedAt) {

        static ThingOfSomebody from(SharedThing thing) {
            return new ThingOfSomebody(
                    thing.access().id(),
                    thing.access().kind(),
                    thing.access().itemId(),
                    thing.name(),
                    thing.owner(),
                    thing.access().right(),
                    thing.access().isNew(),
                    thing.access().givenAt());
        }
    }
}
