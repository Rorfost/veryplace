package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UsernameRepository extends JpaRepository<UsernameEntity, String> {

    @Query("SELECT u FROM UsernameEntity u WHERE u.accountId = :accountId AND u.replacedAt IS NULL")
    Optional<UsernameEntity> findCurrent(UUID accountId);

    @Query("SELECT u FROM UsernameEntity u WHERE u.accountId IN :accountIds AND u.replacedAt IS NULL")
    List<UsernameEntity> findAllCurrent(Collection<UUID> accountIds);

    /** The names from before, the last one first. */
    @Query(
            "SELECT u FROM UsernameEntity u WHERE u.accountId = :accountId AND u.replacedAt IS NOT NULL ORDER BY u.replacedAt DESC")
    List<UsernameEntity> findOld(UUID accountId);

    /** There is at most one, when the time is not longer than the one between two changes. */
    @Query("SELECT u FROM UsernameEntity u WHERE u.accountId = :accountId AND u.replacedAt > :time")
    Optional<UsernameEntity> findReplacedAfter(UUID accountId, Instant time);

    /**
     * Makes this the current username of the account, and returns 0 when it belongs to someone else.
     *
     * <p>One step in the database, so only one of two users can get a name that both want at the same moment.
     */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO usernames (username, account_id) VALUES (:username, :accountId)
            ON CONFLICT (username) DO UPDATE SET replaced_at = NULL
            WHERE usernames.account_id = :accountId
            """)
    int take(String username, UUID accountId);
}
