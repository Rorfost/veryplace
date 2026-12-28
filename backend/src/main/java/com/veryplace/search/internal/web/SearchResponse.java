package com.veryplace.search.internal.web;

import com.veryplace.search.internal.service.SearchPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record SearchResponse(
        List<FoundItemResponse> items,
        @Schema(nullable = true) String nextCursor) {

    static SearchResponse from(SearchPage page) {
        return new SearchResponse(
                page.items().stream().map(FoundItemResponse::from).toList(),
                page.next() == null ? null : page.next().toString());
    }
}
