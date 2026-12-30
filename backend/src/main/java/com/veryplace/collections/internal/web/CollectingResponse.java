package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.Collecting;
import com.veryplace.collections.internal.web.ThingLinksResponse.ThingLinkResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * How other people can add things to my collection.
 *
 * @param needsLogin true lets only people with an account add something
 * @param showsThings people who add something see the names of everything in the collection
 * @param maxThings for each person
 * @param link empty until I start it. It has its own rules, so see its status
 * @param waiting how many things wait for me
 */
record CollectingResponse(
        boolean needsLogin,
        boolean showsThings,
        int maxThings,
        @Schema(nullable = true) ThingLinkResponse link,
        int waiting) {

    static CollectingResponse from(Collecting collecting) {
        return new CollectingResponse(
                collecting.rules().needsLogin(),
                collecting.rules().showsThings(),
                collecting.rules().maxThings(),
                collecting.link() == null ? null : ThingLinkResponse.from(collecting.link()),
                collecting.waiting());
    }
}
