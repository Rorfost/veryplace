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
    public List<BookmarkEntity> find(UUID accountId, UUID cursor, int max) {
        String sql = """
                SELECT * FROM bookmarks
                WHERE account_id = :accountId AND deleted_at IS NULL
                    AND (CAST(:cursor AS UUID) IS NULL OR (created_at, id) < (
                        SELECT created_at, id FROM bookmarks WHERE id = :cursor AND account_id = :accountId))
                ORDER BY created_at DESC, id DESC
                LIMIT :max
                """;

        return entities.createNativeQuery(sql, BookmarkEntity.class)
                .setParameter("accountId", accountId)
                .setParameter("cursor", cursor)
                .setParameter("max", max)
                .getResultList();
    }
}
