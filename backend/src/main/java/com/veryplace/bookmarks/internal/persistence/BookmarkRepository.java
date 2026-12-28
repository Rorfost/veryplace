package com.veryplace.bookmarks.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds only bookmarks that are not in the trash. See {@link BookmarkEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface BookmarkRepository extends JpaRepository<BookmarkEntity, UUID> {

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM bookmarks WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** The bookmarks that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM bookmarks WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** Looks at the time again, because the owner may take the bookmark out of the trash at the same moment. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM bookmarks WHERE id = :id AND deleted_at < :deletedBefore")
    void deleteOldInTheTrash(UUID id, Instant deletedBefore);
}
