package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;

/** What all kinds of links in emails have in common. */
@NoRepositoryBean
public interface EmailLinkRepository<T extends EmailLinkEntity> extends JpaRepository<T, UUID> {

    @Query("SELECT l.accountId FROM #{#entityName} l WHERE l.tokenHash = :tokenHash")
    Optional<UUID> findAccountIdByTokenHash(byte[] tokenHash);

    @Modifying
    @Query("DELETE FROM #{#entityName} l WHERE l.expiresAt <= :now")
    void deleteExpired(Instant now);
}
