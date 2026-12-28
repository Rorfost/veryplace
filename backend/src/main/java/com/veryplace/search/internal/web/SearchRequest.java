package com.veryplace.search.internal.web;

import com.veryplace.search.SearchPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param words what to look for. An item must have all words, and the beginning of a word is enough
 * @param cursor the "nextCursor" of the page before. Leave it out for the first page
 */
record SearchRequest(
        @NotBlank @Size(max = 100) String words,
        @Schema(type = "string") SearchPosition cursor) {

    /** Leaves out the words, because this could appear in the logs. */
    @Override
    public String toString() {
        return "SearchRequest[hidden]";
    }
}
