package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.HistoryEntry;
import com.veryplace.collections.internal.persistence.HistoryEntry.Action;
import com.veryplace.collections.internal.service.CollectionHistory;
import com.veryplace.collections.internal.service.CollectionHistory.DescribedEntry;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What happened in my collection. The newest is first.
 *
 * @param daysKept after this time, an entry is gone
 * @param nextCursor send it to get the next page. Empty on the last page
 */
record HistoryResponse(
        List<Entry> items,
        long daysKept,
        @Schema(nullable = true) UUID nextCursor) {

    static HistoryResponse from(CollectionHistory.Page page, UUID accountId, Map<UUID, Person> people) {
        return new HistoryResponse(
                page.entries().stream()
                        .map(entry -> Entry.from(entry, accountId, people))
                        .toList(),
                CollectionHistory.KEPT_FOR.toDays(),
                page.nextCursor());
    }

    /**
     * @param by who did it
     * @param exists false when the thing is in the trash or gone
     * @param name what I know the thing by. Empty for an empty note, and for a thing that is gone
     * @param placeId only for something that was taken out
     * @param canPutBack true when it can go back to its place
     */
    @Schema(name = "HistoryEntry")
    record Entry(
            UUID id,
            Action action,
            PersonHereResponse by,
            Instant happenedAt,
            ThingKind kind,
            UUID thingId,
            boolean exists,
            @Schema(nullable = true) String name,
            @Schema(nullable = true) UUID placeId,
            boolean canPutBack) {

        static Entry from(DescribedEntry described, UUID accountId, Map<UUID, Person> people) {
            HistoryEntry entry = described.entry();
            Thing thing = described.thing();
            UUID personId = entry.personId() == null ? accountId : entry.personId();

            return new Entry(
                    entry.id(),
                    entry.action(),
                    PersonHereResponse.from(personId, accountId, people),
                    entry.happenedAt(),
                    entry.kind(),
                    entry.thingId(),
                    thing != null,
                    thing == null ? null : thing.name(),
                    entry.placeId(),
                    described.canPutBack());
        }
    }
}
