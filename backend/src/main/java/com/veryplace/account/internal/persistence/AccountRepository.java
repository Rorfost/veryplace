package com.veryplace.account.internal.persistence;

import jakarta.persistence.LockModeType;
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
}
