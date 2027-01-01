package com.veryplace.sharing.internal.persistence;

import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedKindNumbers;
import com.veryplace.sharing.SharingTotals;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SharedItemRepository extends JpaRepository<SharedItemEntity, UUID> {

    boolean existsByCode(String code);

    boolean existsByAccountIdAndName(UUID accountId, String name);

    long countByAccountId(UUID accountId);

    /** What guests shared. */
    long countByAccountIdIsNull();

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

    @Query("""
            SELECT i FROM SharedItemEntity i
            WHERE i.kind = :kind AND i.opensAt > :from AND i.opensAt <= :to
                AND i.turnedOffAt IS NULL AND i.blockedAt IS NULL AND i.contentId IS NOT NULL
            ORDER BY i.opensAt, i.id
            """)
    List<SharedItemEntity> findOpeningBetween(SharedItemKind kind, Instant from, Instant to);

    /** Only the kinds that somebody has shared already. */
    @Query("""
            SELECT new com.veryplace.sharing.SharedKindNumbers(
                i.kind,
                count(i),
                count(i) FILTER (WHERE i.createdAt > :since),
                count(i) FILTER (WHERE i.blockedAt IS NOT NULL),
                sum(i.openCount))
            FROM SharedItemEntity i
            GROUP BY i.kind
            """)
    List<SharedKindNumbers> countKinds(Instant since);

    /** The same for one user. */
    @Query("""
            SELECT new com.veryplace.sharing.SharedKindNumbers(
                i.kind,
                count(i),
                count(i) FILTER (WHERE i.createdAt > :since),
                count(i) FILTER (WHERE i.blockedAt IS NOT NULL),
                sum(i.openCount))
            FROM SharedItemEntity i
            WHERE i.accountId = :accountId
            GROUP BY i.kind
            """)
    List<SharedKindNumbers> countKindsOf(UUID accountId, Instant since);

    @Query("""
            SELECT new com.veryplace.sharing.SharingTotals(i.accountId, count(i), sum(i.openCount))
            FROM SharedItemEntity i
            WHERE i.accountId IN :accountIds
            GROUP BY i.accountId
            """)
    List<SharingTotals> countTotals(Collection<UUID> accountIds);

    /** Without guests, and without users whose items nobody opened. */
    @Query("""
            SELECT i.accountId FROM SharedItemEntity i
            WHERE i.accountId IS NOT NULL
            GROUP BY i.accountId
            HAVING sum(i.openCount) > 0
            ORDER BY sum(i.openCount) DESC, i.accountId
            """)
    List<UUID> findMostOpenedOwners(Limit limit);

    boolean existsByGuestName(String guestName);

    /** The end of a link such as /s/my-guide. It is never both, because the name of a guest cannot look like a code. */
    @Query("SELECT i FROM SharedItemEntity i WHERE i.code = :end OR i.guestName = :end")
    Optional<SharedItemEntity> findByCodeOrGuestName(String end);

    Optional<SharedItemEntity> findByAccountIdAndName(UUID accountId, String name);

    /** Lets only one transaction at a time add items for this account. The lock ends with the transaction. */
    @Query(
            value = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('shared_items ' || :accountId, 0))",
            nativeQuery = true)
    int lockNewItemsOf(UUID accountId);

    /** Use it for everything that only the owner may see. */
    Optional<SharedItemEntity> findByIdAndAccountId(UUID id, UUID accountId);

    List<SharedItemEntity> findAllByAccountIdAndIdIn(UUID accountId, Collection<UUID> ids);

    List<SharedItemEntity> findAllByAccountIdAndKindInOrderByIdDesc(UUID accountId, Collection<SharedItemKind> kinds);

    /** Only the links in the share boxes. */
    @Query("""
            SELECT i FROM SharedItemEntity i
            WHERE i.accountId = :accountId AND i.contentId IN :contentIds AND i.role = MAIN
            """)
    List<SharedItemEntity> findMainLinksTo(UUID accountId, Collection<UUID> contentIds);

    /** The same for things of many users. */
    List<SharedItemEntity> findAllByContentIdInAndRole(Collection<UUID> contentIds, LinkRole role);

    /** Every link to these things. */
    List<SharedItemEntity> findAllByAccountIdAndContentIdInOrderById(UUID accountId, Collection<UUID> contentIds);

    /** Blocked ones stay. */
    @Modifying
    @Query("""
            DELETE FROM SharedItemEntity i
            WHERE i.accountId = :accountId AND i.contentId IN :contentIds AND i.blockedAt IS NULL
            """)
    void deleteLinksTo(UUID accountId, Collection<UUID> contentIds);

    boolean existsByIdInAndBlockedAtIsNotNull(Collection<UUID> ids);

    @Query("SELECT i.id FROM SharedItemEntity i WHERE i.id IN :ids AND i.blockedAt IS NOT NULL")
    Set<UUID> findBlockedAmong(Collection<UUID> ids);

    @Query("SELECT i.id FROM SharedItemEntity i WHERE i.accountId = :accountId AND i.blockedAt IS NOT NULL")
    List<UUID> findBlocked(UUID accountId);

    /** For everything that only the owner may change. Other changes to this item wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM SharedItemEntity i WHERE i.id = :id AND i.accountId = :accountId")
    Optional<SharedItemEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /** For the guest who shared this item. Other changes to it wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM SharedItemEntity i WHERE i.id = :id AND i.guestKeyHash = :keyHash")
    Optional<SharedItemEntity> findAndLockByIdAndGuestKeyHash(UUID id, byte[] keyHash);

    /** The database deletes the content together with the items. */
    @Modifying
    @Query("DELETE FROM SharedItemEntity i WHERE i.accountId IS NULL AND i.expiresAt < :time")
    void deleteGuestItemsThatEndedBefore(Instant time);

    /** Secrets that somebody opened, or that nobody can open anymore. Blocked ones stay. */
    @Modifying
    @Query("""
            DELETE FROM SharedItemEntity i
            WHERE i.kind = SECRET
                AND i.blockedAt IS NULL
                AND (i.expiresAt < :time
                    OR i.id IN (SELECT s.sharedItemId FROM SharedSecretEntity s WHERE s.openedAt < :time))
            """)
    void deleteSecretsThatEndedBefore(Instant time);

    /** One step in the database, so nobody can block the item in between. Returns 0 when it is blocked. */
    @Modifying
    @Query("DELETE FROM SharedItemEntity i WHERE i.id = :id AND i.blockedAt IS NULL")
    int deleteUnlessBlocked(UUID id);

    @Query("SELECT i FROM SharedItemEntity i WHERE i.accountId = :accountId AND i.kind = :kind ORDER BY i.id DESC")
    List<SharedItemEntity> findNewest(UUID accountId, SharedItemKind kind, Limit limit);

    @Query("""
            SELECT i FROM SharedItemEntity i
            WHERE i.accountId = :accountId AND i.kind = :kind AND i.id < :id
            ORDER BY i.id DESC
            """)
    List<SharedItemEntity> findOlderThan(UUID accountId, SharedItemKind kind, UUID id, Limit limit);

    /**
     * Counts one open, and returns 0 when the rules do not allow it.
     *
     * <p>One step in the database, so only one of two people can use the last open at the same moment.
     *
     * @param checkedPasswordHash the hash that the password of the visitor belongs to. The owner may have chosen a new
     *     password since then
     */
    @Modifying
    @Query("""
            UPDATE SharedItemEntity i SET i.openCount = i.openCount + 1
            WHERE i.id = :id
                AND i.blockedAt IS NULL
                AND i.turnedOffAt IS NULL
                AND (i.opensAt IS NULL OR i.opensAt <= :now)
                AND (i.expiresAt IS NULL OR i.expiresAt > :now)
                AND (i.maxOpens IS NULL OR i.openCount < i.maxOpens)
                AND i.passwordHash IS NOT DISTINCT FROM :checkedPasswordHash
            """)
    int countOpen(UUID id, String checkedPasswordHash, Instant now);
}
