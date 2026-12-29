package com.veryplace.bookmarks.internal.persistence;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The bookmarks of one user in a list. */
@Repository
@RequiredArgsConstructor
public class BookmarkList {

    public static final int PAGE_SIZE = 50;

    private final EntityManager entities;
    private final ThingsInCollections collections;

    /**
     * The newest ones first.
     *
     * @param cursor the last bookmark of the page before. Empty for the first page
     */
    @SuppressWarnings("unchecked")
    public List<BookmarkEntity> find(UUID accountId, BookmarkFilter filter, UUID cursor, int max) {
        String sql = """
                SELECT * FROM bookmarks
                WHERE account_id = :accountId AND deleted_at IS NULL
                    AND (CAST(:onlyIds AS UUID[]) IS NULL OR id = ANY(CAST(:onlyIds AS UUID[])))
                    AND (CAST(:tagId AS UUID) IS NULL OR EXISTS (
                        SELECT 1 FROM bookmark_tags WHERE bookmark_id = bookmarks.id AND tag_id = :tagId))
                    AND (CAST(:cursor AS UUID) IS NULL OR (created_at, id) < (
                        SELECT created_at, id FROM bookmarks WHERE id = :cursor AND account_id = :accountId))
                ORDER BY created_at DESC, id DESC
                LIMIT :max
                """;

        return entities.createNativeQuery(sql, BookmarkEntity.class)
                .setParameter("accountId", accountId)
                .setParameter("onlyIds", idsIn(accountId, filter.collectionId()))
                .setParameter("tagId", filter.tagId())
                .setParameter("cursor", cursor)
                .setParameter("max", max)
                .getResultList();
    }

    /** @return {@code null} when the collection does not matter */
    private UUID[] idsIn(UUID accountId, UUID collectionId) {
        return collectionId == null
                ? null
                : collections
                        .findThings(accountId, collectionId, ThingKind.BOOKMARK)
                        .toArray(UUID[]::new);
    }
}
