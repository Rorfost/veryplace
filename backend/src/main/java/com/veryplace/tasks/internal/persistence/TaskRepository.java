package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds only tasks that are not in the trash. See {@link TaskEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface TaskRepository extends JpaRepository<TaskEntity, UUID> {

    Optional<TaskEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** For every change. Other changes to this task wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TaskEntity t WHERE t.id = :id AND t.accountId = :accountId")
    Optional<TaskEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM tasks WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** Also tasks that are done or in the trash, because the user can bring them back. */
    @NativeQuery("SELECT * FROM tasks WHERE account_id = :accountId AND remind_at IS NOT NULL FOR UPDATE")
    List<TaskEntity> findAndLockWithComingReminder(UUID accountId);

    /**
     * Does nothing when the task is not in the trash, or when its time there is over. A reminder that the user missed in
     * the meantime does not come anymore.
     */
    @Modifying
    @NativeQuery("""
            UPDATE tasks SET deleted_at = NULL, remind_at = CASE WHEN remind_at > now() THEN remind_at END
            WHERE id = :id AND account_id = :accountId AND deleted_at >= :deletedSince
            """)
    void takeOutOfTrash(UUID id, UUID accountId, Instant deletedSince);

    @Modifying
    @NativeQuery("DELETE FROM task_tags WHERE tag_id = :tagId")
    void takeTagOffAllTasks(UUID tagId);

    /** The tasks that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM tasks WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** Looks at the time again, because the owner may take the task out of the trash at the same moment. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM tasks WHERE id = :id AND deleted_at < :deletedBefore")
    void deleteOldInTheTrash(UUID id, Instant deletedBefore);
}
