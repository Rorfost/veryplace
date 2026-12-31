package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface AccountPhotoRepository extends JpaRepository<AccountPhotoEntity, UUID> {

    /** Finds only the photo that this account uses now. */
    @Query("""
            SELECT p FROM AccountPhotoEntity p
            WHERE p.id = :id
                AND p.id = (
                    SELECT a.photoId FROM AccountEntity a
                    WHERE a.id = :accountId AND a.deletedAt IS NULL AND a.blockedAt IS NULL)
            """)
    Optional<AccountPhotoEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** Who uses this photo now. Empty for a deleted or blocked account. */
    @Query("SELECT a.id FROM AccountEntity a WHERE a.photoId = :id AND a.deletedAt IS NULL AND a.blockedAt IS NULL")
    Optional<UUID> findUserOf(UUID id);

    /** The oldest photos that no account uses. A deleted account still uses its photo, until the account is removed. */
    @NativeQuery("""
            SELECT p.id FROM account_photos p
            WHERE p.created_at < :createdBefore AND NOT EXISTS (SELECT FROM accounts a WHERE a.photo_id = p.id)
            ORDER BY p.created_at LIMIT :max
            """)
    List<UUID> findUnused(Instant createdBefore, int max);

    @Query("SELECT COALESCE(SUM(p.sizeBytes), 0) FROM AccountPhotoEntity p")
    long countBytes();
}
