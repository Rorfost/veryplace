package com.veryplace.tasks.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;

/**
 * A private task.
 *
 * <p>Searches find only tasks that are not in the trash, so nobody can forget this condition. To reach the others, write
 * the SQL yourself, with {@code nativeQuery = true}.
 */
@Entity
@Table(name = "tasks")
@SQLRestriction("deleted_at IS NULL")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TaskEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String title;

    /** Plain text. Empty when there is nothing more to say. */
    private String description;

    /** Empty while the task is open. */
    private Instant doneAt;

    @CreationTimestamp
    private Instant createdAt;

    /** Empty when the task is not in the trash. */
    private Instant deletedAt;
}
