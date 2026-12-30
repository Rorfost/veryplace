package com.veryplace.search.internal.web;

import com.veryplace.search.SearchFilter;
import com.veryplace.search.SearchKind;
import com.veryplace.search.SearchPosition;
import com.veryplace.search.SearchWords;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/**
 * @param words what to look for. An item must have all words, and the beginning of a word is enough. An empty
 *     text finds everything, the newest first
 * @param kind only items of this kind. Leave it out for all kinds
 * @param period only items of the last 7, 30 or 365 days. Leave it out for all times
 * @param collectionId only what is in this collection. Leave it out for everything
 * @param cursor the "nextCursor" of the page before. Leave it out for the first page
 */
record SearchRequest(
        @NotNull @Size(max = 100) String words,
        SearchKind kind,
        SearchPeriod period,
        UUID collectionId,
        @Schema(type = "string") SearchPosition cursor) {

    /** @param itemIds what is in the collection. {@code null} without one */
    SearchFilter filterFor(UUID accountId, Set<UUID> itemIds) {
        return new SearchFilter(
                Set.of(accountId),
                words.isBlank() ? null : SearchWords.of(words),
                period == null ? null : period.start(),
                itemIds);
    }

    /** Leaves out the words, because this could appear in the logs. */
    @Override
    public String toString() {
        return "SearchRequest[hidden]";
    }
}
