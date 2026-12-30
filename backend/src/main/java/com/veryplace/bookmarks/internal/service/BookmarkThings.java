package com.veryplace.bookmarks.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.NewThing;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedWebsites;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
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

    /** Who has the website already keeps the bookmark as it is. */
    private static final String INSERT = "INSERT INTO bookmarks (account_id, url, title, description) %s"
            + " ON CONFLICT (account_id, url) WHERE deleted_at IS NULL AND NOT added_by_other DO NOTHING";

    private final JdbcClient jdbc;
    private final SharedWebsites websites;

    BookmarkThings(JdbcClient jdbc, SharedWebsites websites) {
        super(jdbc, ThingKind.BOOKMARK, "bookmarks", THINGS);
        this.jdbc = jdbc;

        this.websites = websites;
    }

    @Override
    @Transactional
    public void copy(UUID accountId, UUID bookmarkId, UUID ownerId, Consumer<UUID> afterCopy) {
        copyRow(COPY, accountId, bookmarkId, ownerId, afterCopy);
    }

    @Override
    public Map<UUID, UUID> save(UUID ownerId, Collection<UUID> bookmarkIds, UUID accountId) {
        SqlArrayValue ids = new SqlArrayValue("uuid", bookmarkIds.toArray());

        jdbc.sql(INSERT.formatted("""
                        SELECT :accountId, url, title, description FROM bookmarks
                        WHERE account_id = :ownerId AND id = ANY(:ids) AND deleted_at IS NULL
                        """))
                .param("accountId", accountId)
                .param("ownerId", ownerId)
                .param("ids", ids)
                .update();

        Map<UUID, UUID> copies = new HashMap<>();
        jdbc.sql("""
                        SELECT original.id AS original_id, own.id AS own_id
                        FROM bookmarks original JOIN bookmarks own ON own.url = original.url
                        WHERE original.account_id = :ownerId AND original.id = ANY(:ids) AND original.deleted_at IS NULL
                            AND own.account_id = :accountId AND own.deleted_at IS NULL AND NOT own.added_by_other
                        """)
                .param("ownerId", ownerId)
                .param("ids", ids)
                .param("accountId", accountId)
                .query(row -> {
                    copies.put(row.getObject("original_id", UUID.class), row.getObject("own_id", UUID.class));
                });

        return copies;
    }

    @Override
    public UUID make(UUID accountId, NewThing bookmark) {
        String url = BookmarkUrls.clean(bookmark.url());

        jdbc.sql(INSERT.formatted("VALUES (?, ?, ?, ?)"))
                .params(accountId, url, bookmark.title(), bookmark.text())
                .update();

        return jdbc.sql("""
                        SELECT id FROM bookmarks
                        WHERE account_id = ? AND url = ? AND deleted_at IS NULL AND NOT added_by_other
                        """).params(accountId, url).query(UUID.class).single();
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
