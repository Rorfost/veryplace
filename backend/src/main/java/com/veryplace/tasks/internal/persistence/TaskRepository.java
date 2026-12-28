package com.veryplace.tasks.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds only tasks that are not in the trash. See {@link TaskEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface TaskRepository extends JpaRepository<TaskEntity, UUID> {

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM tasks WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** The tasks that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM tasks WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** Looks at the time again, because the owner may take the task out of the trash at the same moment. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM tasks WHERE id = :id AND deleted_at < :deletedBefore")
    void deleteOldInTheTrash(UUID id, Instant deletedBefore);
}
