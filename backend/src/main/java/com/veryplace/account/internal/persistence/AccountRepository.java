package com.veryplace.account.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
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

public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    /**
     * Deleted long ago, or nobody ever confirmed the email. A new sign-up or a new link in an email starts the time to
     * confirm again.
     */
    String IS_DUE = """
            a.deleted_at <= :deletedUntil
            OR (a.deleted_at IS NULL
                AND a.email_verified_at IS NULL
                AND a.updated_at < :unconfirmedSince
                AND NOT EXISTS (
                    SELECT 1 FROM email_verifications v
                    WHERE v.account_id = a.id AND v.created_at >= :unconfirmedSince))
            """;

    /** Accepts any letter case. Also finds deleted accounts, because their owner may restore them. */
    @Query("SELECT a FROM AccountEntity a WHERE a.email = lower(trim(:email))")
    Optional<AccountEntity> findByEmail(String email);

    /** Also finds deleted accounts. */
    Optional<AccountEntity> findByGoogleId(String googleId);

    /** Other changes to this account wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE a.email = lower(trim(:email))")
    Optional<AccountEntity> findAndLockByEmail(String email);

    /** Other changes to this account wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE a.id = :id")
    Optional<AccountEntity> findAndLockById(UUID id);

    /** Empty for a deleted or blocked account. */
    @Query("SELECT a FROM AccountEntity a WHERE a.id = :id AND a.deletedAt IS NULL AND a.blockedAt IS NULL")
    Optional<AccountEntity> findUsableById(UUID id);

    /** Leaves out deleted and blocked accounts. */
    @Query("SELECT a FROM AccountEntity a WHERE a.id IN :ids AND a.deletedAt IS NULL AND a.blockedAt IS NULL")
    List<AccountEntity> findAllUsable(Collection<UUID> ids);

    /** Accepts any letter case. False for a deleted or blocked account. */
    @Query("""
            SELECT count(a) > 0 FROM AccountEntity a
            WHERE a.id = :id
                AND a.email = lower(trim(:email))
                AND a.emailVerifiedAt IS NOT NULL
                AND a.deletedAt IS NULL
                AND a.blockedAt IS NULL
            """)
    boolean hasConfirmedEmail(UUID id, String email);

    /**
     * For the list of the admin. The newest is first.
     *
     * @param status the name of a {@link com.veryplace.account.UserStatus}. Empty for all
     * @param word a part of the email, the name or a username, in small letters. Empty for all
     */
    @Query("""
            SELECT a FROM AccountEntity a
            WHERE a.id < :before
                AND (:status = '' OR :status = CASE
                    WHEN a.deletedAt IS NOT NULL THEN 'DELETED'
                    WHEN a.blockedAt IS NOT NULL THEN 'BLOCKED'
                    WHEN a.emailVerifiedAt IS NULL THEN 'WAITING'
                    ELSE 'ACTIVE' END)
                AND (:word = ''
                    OR locate(:word, a.email) > 0
                    OR locate(:word, lower(a.name)) > 0
                    OR EXISTS (
                        SELECT 1 FROM UsernameEntity u WHERE u.accountId = a.id AND locate(:word, u.username) > 0))
            ORDER BY a.id DESC
            """)
    List<AccountEntity> search(String status, String word, UUID before, Limit limit);

    /** Each account is in one group, like in {@link AccountEntity#getStatus}. */
    @Query("""
            SELECT new com.veryplace.account.internal.persistence.AccountCounts(
                count(a) FILTER (WHERE a.deletedAt IS NULL AND a.blockedAt IS NULL AND a.emailVerifiedAt IS NOT NULL),
                count(a) FILTER (WHERE a.deletedAt IS NULL AND a.blockedAt IS NULL AND a.emailVerifiedAt IS NOT NULL
                    AND a.createdAt > :since),
                count(a) FILTER (WHERE a.deletedAt IS NULL AND a.blockedAt IS NULL AND a.emailVerifiedAt IS NULL),
                count(a) FILTER (WHERE a.deletedAt IS NULL AND a.blockedAt IS NOT NULL),
                count(a) FILTER (WHERE a.deletedAt IS NOT NULL))
            FROM AccountEntity a
            """)
    AccountCounts countByStatus(Instant since);

    @Query("""
            SELECT count(a) FROM AccountEntity a
            WHERE a.emailVerifiedAt >= :from AND a.emailVerifiedAt < :to AND a.createdAt >= :createdAfter
            """)
    long countConfirmed(Instant from, Instant to, Instant createdAfter);

    /** The same accounts as in {@link #countConfirmed}. */
    @Query("""
            SELECT new com.veryplace.account.internal.persistence.NewUser(a.id, a.emailVerifiedAt, a.lastActiveOn)
            FROM AccountEntity a
            WHERE a.emailVerifiedAt >= :from AND a.emailVerifiedAt < :to AND a.createdAt >= :createdAfter
            """)
    List<NewUser> findConfirmed(Instant from, Instant to, Instant createdAfter);

    /**
     * Leaves the time of the last change as it is, because the user changed nothing.
     *
     * @return 0 when we know this day already, for example from another device
     */
    @Modifying
    @Query("""
            UPDATE AccountEntity a SET a.lastActiveOn = :day
            WHERE a.id = :accountId AND (a.lastActiveOn IS NULL OR a.lastActiveOn < :day)
            """)
    int saveLastActiveDay(UUID accountId, LocalDate day);

    @Modifying
    @NativeQuery("""
            INSERT INTO active_users (day, count) VALUES (:day, 1)
            ON CONFLICT (day) DO UPDATE SET count = active_users.count + 1
            """)
    void countActiveUser(LocalDate day);

    /** {@code null} when we did not count yet on that day. */
    @NativeQuery(
            "SELECT CASE WHEN min(day) <= :day THEN COALESCE(sum(count) FILTER (WHERE day = :day), 0) END FROM active_users")
    Long countActiveUsersOn(LocalDate day);

    /** Everybody who opened VeryPlace on this day or later. */
    @Query("SELECT count(a) FROM AccountEntity a WHERE a.lastActiveOn >= :firstDay")
    long countActiveSince(LocalDate firstDay);

    /** Accounts that the job removes for good, the oldest first. See {@link #IS_DUE}. */
    @NativeQuery("SELECT a.id FROM accounts a WHERE " + IS_DUE + " ORDER BY a.id LIMIT :max")
    List<UUID> findDueForRemoval(Instant deletedUntil, Instant unconfirmedSince, int max);

    /** Empty when the account is not due anymore. Other changes to it wait until our transaction ends. */
    @NativeQuery("SELECT a.* FROM accounts a WHERE a.id = :id AND (" + IS_DUE + ") FOR UPDATE OF a")
    Optional<AccountEntity> findAndLockDueForRemoval(UUID id, Instant deletedUntil, Instant unconfirmedSince);
}
