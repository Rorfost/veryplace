package com.veryplace.bookmarks.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

/**
 * Finds only bookmarks that are not in the trash. See {@link BookmarkEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface BookmarkRepository extends JpaRepository<BookmarkEntity, UUID> {

    /**
     * Waits when another request saves the same website at this moment.
     *
     * @return 0 when the user has this website already
     */
    @Modifying
    @NativeQuery("""
            INSERT INTO bookmarks (account_id, url, title, description)
            VALUES (:accountId, :url, CAST(:title AS TEXT), CAST(:description AS TEXT))
            ON CONFLICT (account_id, url) WHERE deleted_at IS NULL AND NOT added_by_other DO NOTHING
            """)
    int insert(UUID accountId, String url, String title, String description);

    /** Only among the ones that the owner saved. Otherwise it could find two. */
    @Query("SELECT b FROM BookmarkEntity b WHERE b.accountId = :accountId AND b.url = :url AND NOT b.addedByOther")
    Optional<BookmarkEntity> findOwn(UUID accountId, String url);

    Optional<BookmarkEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** For every change. Other changes to this bookmark wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookmarkEntity b WHERE b.id = :id AND b.accountId = :accountId")
    Optional<BookmarkEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /** Also a bookmark of somebody else. Only {@link com.veryplace.access.AccessService} decides who gets it. */
    @Query("SELECT b FROM BookmarkEntity b WHERE b.id = :id")
    Optional<BookmarkEntity> findOfAnybody(UUID id);

    /** The same for a change. Other changes to this bookmark wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookmarkEntity b WHERE b.id = :id")
    Optional<BookmarkEntity> findAndLockOfAnybody(UUID id);

    /** For the answer of a website. Empty when the owner chose another address in the meantime. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookmarkEntity b WHERE b.id = :id AND b.url = :url")
    Optional<BookmarkEntity> findAndLockByIdAndUrl(UUID id, String url);

    @Modifying
    @NativeQuery("DELETE FROM bookmark_tags WHERE tag_id = :tagId")
    void takeTagOffAllBookmarks(UUID tagId);

    /** Does nothing when the bookmark is not in the trash, or when its time there is over. */
    @Modifying
    @NativeQuery("""
            UPDATE bookmarks SET deleted_at = NULL
            WHERE id = :id AND account_id = :accountId AND deleted_at >= :deletedSince
            """)
    void takeOutOfTrash(UUID id, UUID accountId, Instant deletedSince);

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM bookmarks WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** The bookmarks that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM bookmarks WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** For the export. In the order of the IDs, so an item that changes meanwhile never comes two times. */
    @Query("SELECT b FROM BookmarkEntity b WHERE b.accountId = :accountId AND b.id > :after ORDER BY b.id")
    List<BookmarkEntity> findAfter(UUID accountId, UUID after, Limit limit);

    List<BookmarkEntity> findByAccountIdAndIdInOrderById(UUID accountId, Collection<UUID> ids);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
