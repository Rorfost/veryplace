package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Many bookmarks at once, from a file of a browser. The titles come from the file, so we do not visit all these websites.
 */
@Service
@RequiredArgsConstructor
public class BookmarkImport {

    public static final int MAX_AT_ONCE = 200;
    public static final int MAX_CHECKS_AT_ONCE = 1000;

    /** Together 12,000 bookmarks. Nobody has more in a browser. */
    private static final RateLimit IMPORTS = new RateLimit("bookmark-import", 60, Duration.ofHours(1));

    private static final RateLimit CHECKS = new RateLimit("bookmark-import-check", 60, Duration.ofHours(1));

    private final BookmarkImporter importer;
    private final RateLimiter rateLimiter;

    /** @return for each address if this user has it already. In the same order */
    public List<Boolean> findKnown(UUID accountId, List<String> urls) {
        rateLimiter.check(CHECKS, accountId.toString());

        List<String> cleaned = urls.stream().map(BookmarkImport::cleanOrNull).toList();
        Set<String> known = importer.findIds(accountId, withoutNulls(cleaned)).keySet();

        return cleaned.stream().map(url -> url != null && known.contains(url)).toList();
    }

    /**
     * Who has a website already keeps that bookmark as it is.
     *
     * @return the ID of each bookmark, in the same order. {@code null} for an address that no website has
     */
    public List<UUID> save(UUID accountId, List<NewBookmark> bookmarks) {
        rateLimiter.check(IMPORTS, accountId.toString());

        List<String> cleaned =
                bookmarks.stream().map(bookmark -> cleanOrNull(bookmark.url())).toList();
        List<NewBookmark> readable = IntStream.range(0, bookmarks.size())
                .filter(index -> cleaned.get(index) != null)
                // The same website two times in one file keeps its first title.
                .filter(index -> cleaned.indexOf(cleaned.get(index)) == index)
                .mapToObj(index -> {
                    NewBookmark bookmark = bookmarks.get(index);

                    return new NewBookmark(
                            cleaned.get(index), bookmark.title(), bookmark.description(), bookmark.tagIds());
                })
                .toList();

        importer.insert(accountId, readable);
        Map<String, UUID> ids = importer.findIds(accountId, withoutNulls(cleaned));

        return cleaned.stream().map(url -> url == null ? null : ids.get(url)).toList();
    }

    private static List<String> withoutNulls(List<String> urls) {
        return urls.stream().filter(Objects::nonNull).toList();
    }

    /** A browser also saves things such as "javascript:" and "chrome://settings". They are not websites. */
    private static String cleanOrNull(String url) {
        try {
            return BookmarkUrls.clean(url);
        } catch (InvalidBookmarkAddressException | BookmarkAddressTooLongException exception) {
            return null;
        }
    }
}
