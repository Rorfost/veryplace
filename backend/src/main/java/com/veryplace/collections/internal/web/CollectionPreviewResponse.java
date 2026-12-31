package com.veryplace.collections.internal.web;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.service.CollectionSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the list shows of one collection.
 *
 * @param things how many things of each kind are in it. A kind without a thing is missing
 * @param isShared other people can open it now, with its link or because they are in its list
 */
record CollectionPreviewResponse(
        UUID id,
        String name,
        @Schema(nullable = true) String description,
        Instant changedAt,
        List<KindCount> things,
        boolean isShared) {

    record KindCount(ThingKind kind, long count) {}

    static CollectionPreviewResponse from(CollectionSummary summary) {
        CollectionEntity collection = summary.collection();

        return new CollectionPreviewResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.getChangedAt(),
                summary.things().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> new KindCount(entry.getKey(), entry.getValue()))
                        .toList(),
                summary.isShared());
    }
}
