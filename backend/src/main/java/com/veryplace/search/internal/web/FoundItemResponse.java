package com.veryplace.search.internal.web;

import com.veryplace.search.FoundItem;
import com.veryplace.search.SearchKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * One result of the search.
 *
 * @param name the title, or the first words of a text, the address of a bookmark or a link, or the name of a file
 * @param found a part of the text around the first found word. Empty when only the name has it
 * @param url the website of a bookmark. Empty for all other kinds
 * @param owner the name of the person who shares it with me. Empty for my own items
 * @param savedAt the last change of a note. For all other kinds, the time when the user added the item
 */
record FoundItemResponse(
        UUID id,
        SearchKind kind,
        @Schema(nullable = true) String name,
        @Schema(nullable = true) String found,
        @Schema(nullable = true) String url,
        @Schema(nullable = true) String owner,
        Instant savedAt) {

    static FoundItemResponse from(FoundItem item) {
        return from(item, null);
    }

    static FoundItemResponse from(FoundItem item, String owner) {
        return new FoundItemResponse(
                item.id(), item.kind(), item.name(), item.found(), item.url(), owner, item.savedAt());
    }
}
