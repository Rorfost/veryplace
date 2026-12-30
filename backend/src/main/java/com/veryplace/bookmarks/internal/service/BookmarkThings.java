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
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bookmarks for a collection. */
@Component
class BookmarkThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, %s AS name, left(description, %d) AS text, url
            FROM bookmarks
            WHERE deleted_at IS NULL
            """.formatted(BookmarkTrash.NAME, TEXT_LENGTH);

    /** Without the tags, because they are only for the person who saved the website. */
    private static final String COPY = """
            INSERT INTO bookmarks (account_id, url, title, description, added_by_other)
            SELECT :ownerId, url, title, description, TRUE FROM bookmarks
            WHERE id = :thingId AND account_id = :accountId AND deleted_at IS NULL
            RETURNING id
            """;

    private final SharedWebsites websites;

    BookmarkThings(JdbcClient jdbc, SharedWebsites websites) {
        super(jdbc, ThingKind.BOOKMARK, "bookmarks", THINGS);

        this.websites = websites;
    }

    @Override
    @Transactional
    public void copy(UUID accountId, UUID bookmarkId, UUID ownerId, Consumer<UUID> afterCopy) {
        copyRow(COPY, accountId, bookmarkId, ownerId, afterCopy);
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
