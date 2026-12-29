package com.veryplace.bookmarks.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedWebsites;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Bookmarks for a collection. */
@Component
class BookmarkThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, %s AS name, left(description, %d) AS text, url
            FROM bookmarks
            WHERE deleted_at IS NULL
            """.formatted(BookmarkTrash.NAME, TEXT_LENGTH);

    private final SharedWebsites websites;

    BookmarkThings(JdbcClient jdbc, SharedWebsites websites) {
        super(jdbc, ThingKind.BOOKMARK, THINGS);

        this.websites = websites;
    }

    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> bookmarkIds) {
        List<Thing> bookmarks = find(ownerId, bookmarkIds);
        Set<String> dangerous =
                websites.findDangerous(bookmarks.stream().map(Thing::url).toList());

        return bookmarks.stream()
                .filter(bookmark -> dangerous.contains(bookmark.url()))
                .collect(Collectors.toMap(Thing::id, _ -> HiddenReason.DANGEROUS_WEBSITE));
    }
}
