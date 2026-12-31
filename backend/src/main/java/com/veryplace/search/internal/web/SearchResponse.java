package com.veryplace.search.internal.web;

import com.veryplace.search.internal.service.SearchPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * @param collections up to 5 collections that fit. Only on the first page of a search in all kinds
 * @param shared up to 10 things of other people that I can open. Only on the first page of a search with words
 * @param nextCursor send it back to get the next page. Empty on the last page
 */
record SearchResponse(
        List<FoundItemResponse> collections,
        List<FoundItemResponse> items,
        List<FoundItemResponse> shared,
        @Schema(nullable = true) String nextCursor) {

    static SearchResponse from(SearchPage page) {
        return new SearchResponse(
                page.collections().stream().map(FoundItemResponse::from).toList(),
                page.items().stream().map(FoundItemResponse::from).toList(),
                page.shared().items().stream()
                        .map(item -> FoundItemResponse.from(
                                item, page.shared().owners().get(item.ownerId())))
                        .toList(),
                page.next() == null ? null : page.next().toString());
    }
}
