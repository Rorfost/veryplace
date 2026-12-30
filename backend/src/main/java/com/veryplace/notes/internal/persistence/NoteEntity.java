package com.veryplace.notes.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import com.veryplace.notes.internal.format.NoteContent;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * A note. {@link NoteRepository#insert} makes a new one.
 *
 * <p>Searches find only notes that are not in the trash, so nobody can forget this condition. To reach the others,
 * write the SQL yourself, with {@code nativeQuery = true}.
 *
 * <p>Saves only the columns that changed, because the text can be long.
 */
@Entity
@DynamicUpdate
@Table(name = "notes")
@SQLRestriction("deleted_at IS NULL")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoteEntity implements OwnedThing {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    /** Empty when the note has no title. */
    private String title;

    /** JSON from {@link NoteContent}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String content;

    /** The same content without a format. */
    @Column(nullable = false)
    private String text;

    /** The tags belong to the module {@code tags}. */
    @ElementCollection(fetch = FetchType.EAGER)
    @BatchSize(size = 50)
    @CollectionTable(name = "note_tags", joinColumns = @JoinColumn(name = "note_id"))
    @Column(name = "tag_id")
    private Set<UUID> tagIds = new HashSet<>();

    private boolean pinned;

    /** One more after each new title or text. */
    private int version;

    @Column(nullable = false)
    private Instant createdAt;

    /** The last new title or text. */
    @Column(nullable = false)
    private Instant changedAt;

    /** Who wrote the title and text that are here now. Empty for the owner. */
    private UUID writtenBy;

    /** Empty when the note is not in the trash. */
    private Instant deletedAt;

    @Override
    public AccessKind accessKind() {
        return AccessKind.NOTE;
    }

    public boolean isBlank() {
        return title == null && text.isBlank();
    }

    public boolean isWrittenBy(UUID personId) {
        return personId.equals(getWriterId());
    }

    /** Who wrote the title and text that are here now, also when it was the owner. */
    public UUID getWriterId() {
        return writtenBy == null ? accountId : writtenBy;
    }

    /** @param otherContent {@code null} compares only the title */
    public boolean has(String otherTitle, NoteContent otherContent) {
        return Objects.equals(title, otherTitle) && (otherContent == null || otherContent.isSameAs(content));
    }

    /**
     * @param newTitle {@code null} removes the title
     * @param newContent {@code null} keeps the content
     */
    public void write(UUID personId, String newTitle, NoteContent newContent) {
        title = newTitle;

        if (newContent != null) {
            content = newContent.json();
            text = newContent.text();
        }

        writtenBy = personId.equals(accountId) ? null : personId;
        version++;
        changedAt = Instant.now();
    }

    /** Only for a new note, in a collection of somebody else. */
    public void startAs(UUID personId) {
        writtenBy = personId.equals(accountId) ? null : personId;
    }

    public void pin(boolean toTheTop) {
        pinned = toTheTop;
    }

    /** @param newTagIds tags of the same user */
    public void changeTags(Set<UUID> newTagIds) {
        tagIds.retainAll(newTagIds);
        tagIds.addAll(newTagIds);
    }

    /** From now on, no search finds the note. */
    public void moveToTrash() {
        deletedAt = Instant.now();
    }
}
