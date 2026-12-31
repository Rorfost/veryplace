package com.veryplace.collections.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

/**
 * Finds only collections that are not in the trash. See {@link CollectionEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface CollectionRepository extends JpaRepository<CollectionEntity, UUID> {

    long countByAccountId(UUID accountId);

    /** The one that changed last comes first. */
    @Query("SELECT c FROM CollectionEntity c WHERE c.accountId = :accountId ORDER BY c.changedAt DESC, c.id DESC")
    List<CollectionEntity> findAllOf(UUID accountId);

    Optional<CollectionEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** Also a collection of somebody else. Only {@link com.veryplace.access.AccessService} decides who gets it. */
    @Query("SELECT c FROM CollectionEntity c WHERE c.id = :id")
    Optional<CollectionEntity> findOfAnybody(UUID id);

    /** The same for a change. Other changes wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CollectionEntity c WHERE c.id = :id")
    Optional<CollectionEntity> findAndLockOfAnybody(UUID id);

    @Query("SELECT c FROM CollectionEntity c WHERE c.accountId = :accountId AND c.id IN :ids")
    List<CollectionEntity> findAllByIds(UUID accountId, Collection<UUID> ids);

    /** For every change, also of the things in it. Other changes wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CollectionEntity c WHERE c.id = :id AND c.accountId = :accountId")
    Optional<CollectionEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /** Does nothing when the collection is not in the trash, or when its time there is over. */
    @Modifying
    @NativeQuery("""
            UPDATE collections SET deleted_at = NULL
            WHERE id = :id AND account_id = :accountId AND deleted_at >= :deletedSince
            """)
    void takeOutOfTrash(UUID id, UUID accountId, Instant deletedSince);

    /** The collections that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM collections WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    @NativeQuery("""
            SELECT c.* FROM collections c JOIN collections_from_folders f ON f.collection_id = c.id
            WHERE f.folder_id = :folderId AND c.account_id = :accountId AND c.deleted_at IS NULL
            """)
    Optional<CollectionEntity> findByOldFolder(UUID folderId, UUID accountId);

    Optional<CollectionEntity> findByCoverPictureId(UUID pictureId);

    /** Also of collections in the trash. */
    @NativeQuery("SELECT cover_picture_id FROM collections WHERE cover_picture_id IN (:pictureIds)")
    Set<UUID> findUsedCovers(Collection<UUID> pictureIds);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
