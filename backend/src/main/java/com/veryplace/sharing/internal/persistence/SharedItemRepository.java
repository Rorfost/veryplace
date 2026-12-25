package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SharedItemRepository extends JpaRepository<SharedItemEntity, UUID> {

    boolean existsByCode(String code);

    boolean existsByAccountIdAndName(UUID accountId, String name);

    /** Use it for everything that only the owner may do. */
    Optional<SharedItemEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /**
     * Counts one open, and returns 0 when the rules do not allow it.
     *
     * <p>One step in the database, so only one of two people can use the last open at the same moment.
     *
     * @param checkedPasswordHash the hash that the password of the visitor belongs to. The owner may have chosen a new
     *     password since then
     */
    @Modifying
    @Query("""
            UPDATE SharedItemEntity i SET i.openCount = i.openCount + 1
            WHERE i.id = :id
                AND i.turnedOffAt IS NULL
                AND (i.expiresAt IS NULL OR i.expiresAt > :now)
                AND (i.maxOpens IS NULL OR i.openCount < i.maxOpens)
                AND i.passwordHash IS NOT DISTINCT FROM :checkedPasswordHash
            """)
    int countOpen(UUID id, String checkedPasswordHash, Instant now);
}
