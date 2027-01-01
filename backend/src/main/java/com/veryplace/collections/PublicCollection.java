package com.veryplace.collections;

import java.time.Instant;
import java.util.UUID;

/**
 * A collection that its owner published, as everybody may see it.
 *
 * @param description plain text. {@code null} when there is nothing more to say
 * @param coverPattern {@code null} without a cover, and with an own picture
 * @param coverPictureId {@code null} without a cover, and with one of our patterns
 * @param things how many things others can see in it
 * @param path its public link without the domain. {@code null} when not everybody can open it now. Then show it to nobody
 */
public record PublicCollection(
        UUID id,
        UUID ownerId,
        String name,
        String description,
        CoverPattern coverPattern,
        UUID coverPictureId,
        Instant publishedAt,
        int things,
        String path) {}
