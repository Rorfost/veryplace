package com.veryplace.search.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.search.SearchedCollections;
import com.veryplace.search.internal.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
class SearchController {

    private final SearchService search;
    private final SearchedCollections collections;

    /** It changes nothing. It is a POST, because many servers write every address into a log, and the words are private. */
    @Operation(
            summary = "Search in everything I have",
            description =
                    "Finds notes, tasks, bookmarks, files, links, texts and secrets. Items with all words in their name"
                            + " come first, then the newest. Files are found only by their name, and secrets only by their"
                            + " label. Collections are found by their name and their description, and have a list of their"
                            + " own, and so do the things of other people. Items in the trash are never found. Without words, it shows the newest items.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping
    SearchResponse search(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody SearchRequest request) {
        Set<UUID> itemIds =
                request.collectionId() == null ? null : collections.findThings(accountId, request.collectionId());

        return SearchResponse.from(
                search.find(accountId, request.filterFor(accountId, itemIds), request.kind(), request.cursor()));
    }
}
