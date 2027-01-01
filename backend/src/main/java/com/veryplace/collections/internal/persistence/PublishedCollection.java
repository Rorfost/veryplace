package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.CoverPattern;
import java.time.Instant;
import java.util.UUID;

/** @param things how many things are in it, without the private ones */
public record PublishedCollection(
        UUID id,
        UUID accountId,
        String name,
        String description,
        CoverPattern coverPattern,
        UUID coverPictureId,
        Instant publishedAt,
        int things) {}
