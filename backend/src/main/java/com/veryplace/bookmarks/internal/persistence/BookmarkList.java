package com.veryplace.bookmarks.internal.persistence;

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
                    AND (CAST(:folderId AS UUID) IS NULL OR folder_id = :folderId)
                    AND (CAST(:tagId AS UUID) IS NULL OR EXISTS (
                        SELECT 1 FROM bookmark_tags WHERE bookmark_id = bookmarks.id AND tag_id = :tagId))
                    AND (CAST(:cursor AS UUID) IS NULL OR (created_at, id) < (
                        SELECT created_at, id FROM bookmarks WHERE id = :cursor AND account_id = :accountId))
                ORDER BY created_at DESC, id DESC
                LIMIT :max
                """;

        return entities.createNativeQuery(sql, BookmarkEntity.class)
                .setParameter("accountId", accountId)
                .setParameter("folderId", filter.folderId())
                .setParameter("tagId", filter.tagId())
                .setParameter("cursor", cursor)
                .setParameter("max", max)
                .getResultList();
    }
}
