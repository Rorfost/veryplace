package com.veryplace.account.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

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

    Optional<AccountEntity> findByIdAndDeletedAtIsNull(UUID id);

    /** Accepts any letter case. False for a deleted account. */
    @Query("""
            SELECT count(a) > 0 FROM AccountEntity a
            WHERE a.id = :id
                AND a.email = lower(trim(:email))
                AND a.emailVerifiedAt IS NOT NULL
                AND a.deletedAt IS NULL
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

    long countByEmailVerifiedAtIsNotNullAndDeletedAtIsNull();

    long countByEmailVerifiedAtIsNotNullAndDeletedAtIsNullAndCreatedAtAfter(Instant time);

    long countByEmailVerifiedAtIsNullAndDeletedAtIsNull();

    long countByDeletedAtIsNotNull();
}
