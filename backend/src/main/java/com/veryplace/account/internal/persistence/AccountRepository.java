package com.veryplace.account.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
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

    long countByEmailVerifiedAtIsNotNullAndDeletedAtIsNull();

    long countByEmailVerifiedAtIsNotNullAndDeletedAtIsNullAndCreatedAtAfter(Instant time);

    long countByEmailVerifiedAtIsNullAndDeletedAtIsNull();

    long countByDeletedAtIsNotNull();
}
