package com.veryplace.profiles.internal.web;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.Covers;
import com.veryplace.profiles.internal.persistence.ProfileLayout;
import com.veryplace.profiles.internal.service.PublicProfile;
import com.veryplace.profiles.internal.service.PublicProfileService;
import com.veryplace.profiles.internal.service.ShownThing;
import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * What everybody sees on the page of a user. Never add an ID, or anything that the user did not put there.
 *
 * @param username the current one. Send the visitor to its address when it is not the one in the request
 * @param photoUrl where the photo is. Empty when the page shows none
 * @param thingsFirst the things come before the links
 */
record PublicProfileResponse(
        String username,
        String name,
        @Schema(nullable = true) String photoUrl,
        @Schema(nullable = true) String about,
        ProfileLayout layout,
        boolean thingsFirst,
        List<ProfileLinkResponse> links,
        List<PublicThing> things) {

    static PublicProfileResponse from(PublicProfile found) {
        return new PublicProfileResponse(
                found.username(),
                found.name(),
                PublicProfileService.photoUrl(found.username(), found.photoId()),
                found.profile().about(),
                found.profile().layout(),
                found.profile().thingsFirst(),
                found.links().stream().map(ProfileLinkResponse::from).toList(),
                found.things().stream().map(PublicThing::from).toList());
    }

    /**
     * @param name empty for a note without words
     * @param things how many things are in a collection. Empty for every other kind
     * @param coverPattern only for a collection with one of our patterns
     * @param coverUrl where the own picture of a collection is. Empty without one
     * @param path the link that opens it, without the domain
     */
    record PublicThing(
            SharedItemKind kind,
            @Schema(nullable = true) String name,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) Integer things,
            @Schema(nullable = true) CoverPattern coverPattern,
            @Schema(nullable = true) String coverUrl,
            String path) {

        static PublicThing from(ShownThing shown) {
            return new PublicThing(
                    shown.kind(),
                    shown.thing().name(),
                    shown.thing().text(),
                    shown.thing().things(),
                    shown.thing().coverPattern(),
                    Covers.publicUrl(shown.thing().coverPictureId()),
                    shown.link().path());
        }
    }
}
