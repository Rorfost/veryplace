package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The tasks of one user in a list. */
@Repository
@RequiredArgsConstructor
public class TaskList {

    public static final int PAGE_SIZE = 50;

    /** What was done last comes first. */
    private static final String LAST_DONE_FIRST = "-extract(epoch FROM done_at), id";

    private final EntityManager entities;

    /**
     * @param today where the user is
     * @param cursor the last task of the page before. Empty for the first page
     */
    @SuppressWarnings("unchecked")
    public List<TaskEntity> find(
            UUID accountId, LocalDate today, TaskFilter filter, TaskSort sort, UUID cursor, int max) {
        String order = filter.view() == TaskView.DONE ? LAST_DONE_FIRST : sort.columns;

        String sql = """
                SELECT tasks.* FROM tasks, (SELECT CAST(:today AS DATE) AS today) AS calendar
                WHERE account_id = :accountId AND deleted_at IS NULL AND %1$s
                    AND (CAST(:priority AS TEXT) IS NULL OR priority = :priority)
                    AND (CAST(:tagId AS UUID) IS NULL OR EXISTS (
                        SELECT 1 FROM task_tags WHERE task_id = tasks.id AND tag_id = :tagId))
                    AND (CAST(:cursor AS UUID) IS NULL OR (%2$s) > (
                        SELECT %2$s FROM tasks WHERE id = :cursor AND account_id = :accountId))
                ORDER BY %2$s
                LIMIT :max
                """.formatted(filter.view().condition, order);

        return entities.createNativeQuery(sql, TaskEntity.class)
                .setParameter("accountId", accountId)
                .setParameter("today", today)
                .setParameter("priority", nameOf(filter.priority()))
                .setParameter("tagId", filter.tagId())
                .setParameter("cursor", cursor)
                .setParameter("max", max)
                .getResultList();
    }

    private static String nameOf(TaskPriority priority) {
        return priority == null ? null : priority.name();
    }
}
