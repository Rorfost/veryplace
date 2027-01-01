package com.veryplace.profiles.internal.web;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.Covers;
import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLayout;
import com.veryplace.profiles.internal.service.MyProfile;
import com.veryplace.profiles.internal.service.ShownThing;
import com.veryplace.profiles.internal.service.WhyHidden;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * My public page, also when it is off. The name, the username and the photo are in my account.
 *
 * @param isOn true when I show the page to everybody
 * @param blockReason why VeryPlace stopped the page. Empty for all others
 * @param things in my order. Also the ones that visitors do not see now
 */
record MyProfileResponse(
        boolean isOn,
        @Schema(nullable = true) BlockReason blockReason,
        @Schema(nullable = true) String about,
        boolean showsPhoto,
        ProfileLayout layout,
        boolean thingsFirst,
        List<ProfileLinkResponse> links,
        List<MyThing> things) {

    static MyProfileResponse from(MyProfile found) {
        Profile profile = found.profile();

        return new MyProfileResponse(
                profile.isOn(),
                profile.blockReason(),
                profile.about(),
                profile.showsPhoto(),
                profile.layout(),
                profile.thingsFirst(),
                found.links().stream().map(ProfileLinkResponse::from).toList(),
                found.things().stream().map(MyThing::from).toList());
    }

    /**
     * @param id the thing, such as the collection
     * @param name empty for a note without words
     * @param things how many things visitors find in a collection. Empty for every other kind
     * @param coverPattern only for a collection with one of our patterns
     * @param coverUrl where the own picture of a collection is. Empty without one
     * @param path the link that visitors open, without the domain
     * @param whyHidden empty when visitors see it
     */
    record MyThing(
            SharedItemKind kind,
            UUID id,
            @Schema(nullable = true) String name,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) Integer things,
            @Schema(nullable = true) CoverPattern coverPattern,
            @Schema(nullable = true) String coverUrl,
            String path,
            @Schema(nullable = true) WhyHidden whyHidden) {

        static MyThing from(ShownThing shown) {
            return new MyThing(
                    shown.kind(),
                    shown.thing().id(),
                    shown.thing().name(),
                    shown.thing().text(),
                    shown.thing().things(),
                    shown.thing().coverPattern(),
                    Covers.publicUrl(shown.thing().coverPictureId()),
                    shown.link().path(),
                    shown.whyHidden());
        }
    }
}
