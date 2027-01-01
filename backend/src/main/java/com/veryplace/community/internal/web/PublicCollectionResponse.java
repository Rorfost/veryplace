package com.veryplace.community.internal.web;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.Covers;
import com.veryplace.collections.PublicCollection;
import com.veryplace.community.internal.service.ShownCollection;
import com.veryplace.profiles.PublicPerson;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A public collection in a list. Never add anything here that only its owner may know.
 *
 * @param description plain text. Empty when there is nothing more to say
 * @param coverPattern one of our patterns. Empty without a cover, and with an own picture
 * @param coverUrl where the own picture is. Empty without one
 * @param things how many things are in it
 * @param path the link that opens it, without the domain
 * @param thanks how many people said thank you
 * @param saves how many people saved an own copy
 * @param isThanked I said thank you. Always false without a login
 * @param isMine I am the author
 */
record PublicCollectionResponse(
        UUID id,
        String name,
        @Schema(nullable = true) String description,
        @Schema(nullable = true) CoverPattern coverPattern,
        @Schema(nullable = true) String coverUrl,
        int things,
        String path,
        Instant publishedAt,
        AuthorResponse author,
        int thanks,
        int saves,
        boolean isThanked,
        boolean isMine) {

    static PublicCollectionResponse from(ShownCollection shown) {
        PublicCollection collection = shown.collection();

        return new PublicCollectionResponse(
                collection.id(),
                collection.name(),
                collection.description(),
                collection.coverPattern(),
                Covers.publicUrl(collection.coverPictureId()),
                collection.things(),
                collection.path(),
                collection.publishedAt(),
                AuthorResponse.from(shown.author()),
                shown.numbers().thanks(),
                shown.numbers().saves(),
                shown.isThanked(),
                shown.isMine());
    }

    /** @param photoUrl where the photo is. Empty when the profile shows none */
    record AuthorResponse(
            String username,
            String name,
            @Schema(nullable = true) String photoUrl) {

        static AuthorResponse from(PublicPerson author) {
            return new AuthorResponse(author.username(), author.name(), author.photoUrl());
        }
    }
}
