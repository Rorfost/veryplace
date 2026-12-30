package com.veryplace.tasks.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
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
public class TaskEntity implements OwnedThing {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String title;

    /** Plain text. Empty when there is nothing more to say. */
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskPriority priority = TaskPriority.NONE;

    /** Empty when the task has no due date. */
    @Embedded
    private Due due;

    /** Empty when the user wants no reminder. */
    @Embedded
    private Reminder reminder;

    /** The exact moment of the reminder. Empty when no reminder will come. */
    private Instant remindAt;

    /** The tags belong to the module {@code tags}. Read for a whole page of tasks at once. */
    @ElementCollection(fetch = FetchType.EAGER)
    @BatchSize(size = TaskList.PAGE_SIZE)
    @CollectionTable(name = "task_tags", joinColumns = @JoinColumn(name = "task_id"))
    @Column(name = "tag_id")
    private Set<UUID> tagIds = new HashSet<>();

    /** Empty while the task is open. */
    private Instant doneAt;

    @CreationTimestamp
    private Instant createdAt;

    /** Empty when the task is not in the trash. */
    private Instant deletedAt;

    public TaskEntity(UUID accountId, String title) {
        this.accountId = accountId;
        this.title = title;
    }

    @Override
    public AccessKind accessKind() {
        return AccessKind.TASK;
    }

    public void rename(String newTitle) {
        title = newTitle;
    }

    /** @param newDescription {@code null} removes it */
    public void describe(String newDescription) {
        description = newDescription;
    }

    public void prioritize(TaskPriority newPriority) {
        priority = newPriority;
    }

    /**
     * A reminder whose time is already over does not come.
     *
     * @param newDue {@code null} removes the due date
     * @param newReminder {@code null} removes the reminder. Only a custom one works without a due date
     */
    public void schedule(Due newDue, Reminder newReminder, ZoneId timeZone) {
        due = newDue;
        reminder = newReminder;

        moveReminderTo(timeZone);
        dropMissedReminder();
    }

    /** Keeps a moment that is just over, so nobody loses a reminder on the way to another country. */
    public void moveReminderTo(ZoneId timeZone) {
        remindAt = reminder == null ? null : reminder.momentFor(due, timeZone);
    }

    private void dropMissedReminder() {
        if (remindAt != null && !remindAt.isAfter(Instant.now())) {
            remindAt = null;
        }
    }

    /** @param newTagIds tags of the same user */
    public void changeTags(Set<UUID> newTagIds) {
        tagIds.retainAll(newTagIds);
        tagIds.addAll(newTagIds);
    }

    /** A task that is done already keeps its first time. */
    public void finish() {
        if (doneAt == null) {
            doneAt = Instant.now();
        }
    }

    public void reopen() {
        if (doneAt != null) {
            doneAt = null;
            dropMissedReminder();
        }
    }

    /** From now on, no search finds the task. */
    public void moveToTrash() {
        deletedAt = Instant.now();
    }
}
