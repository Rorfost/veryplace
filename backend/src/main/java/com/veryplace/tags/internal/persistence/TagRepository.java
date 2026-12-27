package com.veryplace.tags.internal.persistence;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TagRepository extends JpaRepository<TagEntity, UUID> {

    long countByAccountId(UUID accountId);

    /** From A to Z. */
    @Query("SELECT t FROM TagEntity t WHERE t.accountId = :accountId ORDER BY lower(t.name)")
    List<TagEntity> findAllOf(UUID accountId);

    Optional<TagEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** Nobody can delete these tags until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT t FROM TagEntity t WHERE t.id IN :ids AND t.accountId = :accountId")
    List<TagEntity> findAndLockByIdInAndAccountId(Collection<UUID> ids, UUID accountId);

    /** @return 0 when the user has no such tag */
    @Modifying
    @Query("DELETE FROM TagEntity t WHERE t.id = :id AND t.accountId = :accountId")
    int deleteByIdAndAccountId(UUID id, UUID accountId);
}
