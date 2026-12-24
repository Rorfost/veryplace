package com.veryplace.account.internal.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PasswordResetRepository extends JpaRepository<PasswordResetEntity, UUID> {

    @Query("SELECT r.accountId FROM PasswordResetEntity r WHERE r.tokenHash = :tokenHash")
    Optional<UUID> findAccountIdByTokenHash(byte[] tokenHash);
}
