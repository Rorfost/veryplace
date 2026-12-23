package com.veryplace.account.internal.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    /** Accepts any letter case. Also finds deleted accounts, because their owner may restore them. */
    @Query("SELECT a FROM AccountEntity a WHERE a.email = lower(trim(:email))")
    Optional<AccountEntity> findByEmail(String email);

    Optional<AccountEntity> findByIdAndDeletedAtIsNull(UUID id);
}
