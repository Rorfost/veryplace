package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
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

    /** Also a task of somebody else. Only {@link com.veryplace.access.AccessService} decides who gets it. */
    @Query("SELECT t FROM TaskEntity t WHERE t.id = :id")
    Optional<TaskEntity> findOfAnybody(UUID id);

    /** The same for a change. Other changes to this task wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TaskEntity t WHERE t.id = :id")
    Optional<TaskEntity> findAndLockOfAnybody(UUID id);

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM tasks WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** Users with a reminder that is due now. Who waits for the longest time comes first. */
    @NativeQuery("""
            SELECT account_id FROM tasks
            WHERE remind_at <= :now AND done_at IS NULL AND deleted_at IS NULL
            GROUP BY account_id
            ORDER BY min(remind_at)
            LIMIT :max
            """)
    List<UUID> findUsersToRemind(Instant now, int max);

    @Query("""
            SELECT t FROM TaskEntity t
            WHERE t.accountId = :accountId AND t.remindAt <= :now AND t.doneAt IS NULL
            ORDER BY t.remindAt, t.id
            """)
    List<TaskEntity> findAllToRemind(UUID accountId, Instant now, Limit limit);

    /** Leaves a new moment alone, which the user may have chosen while the email went out. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE tasks SET remind_at = NULL WHERE id = :id AND remind_at = :remindAt")
    void markReminderAsSent(UUID id, Instant remindAt);

    /** Also for tasks that are done or in the trash. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE tasks SET remind_at = NULL WHERE remind_at < :time")
    void dropRemindersBefore(Instant time);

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

    /** For the export. In the order of the IDs, so an item that changes meanwhile never comes two times. */
    @Query("SELECT x FROM TaskEntity x WHERE x.accountId = :accountId AND x.id > :after ORDER BY x.id")
    List<TaskEntity> findAfter(UUID accountId, UUID after, Limit limit);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
