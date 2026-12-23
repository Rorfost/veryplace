package com.veryplace.account.internal.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EmailVerificationRepository extends JpaRepository<EmailVerificationEntity, UUID> {

    @Query("SELECT v.accountId FROM EmailVerificationEntity v WHERE v.tokenHash = :tokenHash")
    Optional<UUID> findAccountIdByTokenHash(byte[] tokenHash);
}
