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

    @Query("SELECT u FROM UsernameEntity u WHERE u.accountId = :accountId AND u.reservedUntil IS NULL")
    Optional<UsernameEntity> findCurrent(UUID accountId);

    /** The username before the current one. Empty when it is not reserved anymore. */
    @Query("SELECT u FROM UsernameEntity u WHERE u.accountId = :accountId AND u.reservedUntil > :now")
    Optional<UsernameEntity> findReserved(UUID accountId, Instant now);

    /** Returns only the ones that someone uses or still has reserved. */
    @Query("""
            SELECT u FROM UsernameEntity u
            WHERE u.username IN :usernames AND (u.reservedUntil IS NULL OR u.reservedUntil > :now)
            """)
    List<UsernameEntity> findTaken(Collection<String> usernames, Instant now);

    /**
     * Makes this the current username of the account, and returns 0 when someone else has it.
     *
     * <p>One step in the database, so only one of two users can get a name that both want at the same moment.
     */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO usernames (username, account_id) VALUES (:username, :accountId)
            ON CONFLICT (username) DO UPDATE SET account_id = excluded.account_id, reserved_until = NULL
            WHERE usernames.reserved_until <= :now
            """)
    int take(String username, UUID accountId, Instant now);

    @Modifying
    @Query("DELETE FROM UsernameEntity u WHERE u.accountId = :accountId AND u.reservedUntil IS NOT NULL")
    void deleteOld(UUID accountId);

    @Modifying
    @Query("DELETE FROM UsernameEntity u WHERE u.reservedUntil <= :now")
    void deleteExpired(Instant now);
}
