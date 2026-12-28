package com.veryplace.search.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.search.FoundItem;
import com.veryplace.search.Search;
import com.veryplace.search.SearchPosition;
import com.veryplace.search.SearchWords;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puts the results of all modules together. */
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final int PAGE_SIZE = 20;

    /** One more than a page has, so we know if there is a next page. */
    private static final int ONE_MORE = PAGE_SIZE + 1;

    /** The website searches while the user types. */
    private static final RateLimit SEARCHES = new RateLimit("search", 1800, Duration.ofHours(1));

    private final List<Search> searches;
    private final RateLimiter rateLimiter;

    /**
     * @param typed what the user looks for. Only signs find nothing
     * @param after the last item of the page before. {@code null} for the first page
     */
    @Transactional(readOnly = true)
    public SearchPage find(UUID accountId, String typed, SearchPosition after) {
        rateLimiter.check(SEARCHES, accountId.toString());

        SearchWords words = SearchWords.of(typed);

        if (words.isEmpty()) {
            return new SearchPage(List.of(), null);
        }

        List<FoundItem> found = searches.stream()
                .flatMap(search -> search.find(accountId, words, after, ONE_MORE).stream())
                .sorted(FoundItem.BEST_FIRST)
                .limit(ONE_MORE)
                .toList();

        List<FoundItem> page = found.stream().limit(PAGE_SIZE).toList();

        return new SearchPage(page, found.size() == ONE_MORE ? page.getLast().position() : null);
    }
}
