package com.veryplace.collections.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import com.veryplace.collections.CoverPattern;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;

/**
 * A collection. A user has each name only once, also with other capital letters.
 *
 * <p>Searches find only collections that are not in the trash, so nobody can forget this condition. To reach the others,
 * write the SQL yourself, with {@code nativeQuery = true}.
 */
@Entity
@Table(name = "collections")
@SQLRestriction("deleted_at IS NULL")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CollectionEntity implements OwnedThing {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String name;

    /** Plain text. Empty when there is nothing more to say. */
    private String description;

    @Column(nullable = false)
    private Instant createdAt;

    /** The last change of the name, the description or the things in it. */
    @Column(nullable = false)
    private Instant changedAt;

    /** Empty when the collection is not in the trash. */
    private Instant deletedAt;

    /** Visitors see the name of the owner. */
    @Column(nullable = false)
    private boolean showsOwner;

    /** Everything in the collection is a step that each person can tick off alone. */
    @Column(nullable = false)
    private boolean hasSteps;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private CollectionLook look;

    /** Empty without a cover, and with an own picture. */
    @Enumerated(EnumType.STRING)
    private CoverPattern coverPattern;

    /** Empty without a cover, and with one of our patterns. */
    private UUID coverPictureId;

    public CollectionEntity(UUID accountId, String name, String description) {
        this.accountId = accountId;
        this.name = name;
        this.description = description;
        this.createdAt = Instant.now();
        this.changedAt = createdAt;
        this.look = CollectionLook.LIST;
    }

    @Override
    public AccessKind accessKind() {
        return AccessKind.COLLECTION;
    }

    public void rename(String newName) {
        name = newName;
        markAsChanged();
    }

    /** @param newDescription {@code null} removes it */
    public void describe(String newDescription) {
        description = newDescription;
        markAsChanged();
    }

    public void showOwner(boolean isShown) {
        showsOwner = isShown;
        markAsChanged();
    }

    public void useSteps(boolean isOn) {
        hasSteps = isOn;
        markAsChanged();
    }

    public void lookLike(CollectionLook newLook) {
        look = newLook;
        markAsChanged();
    }

    /** With a pattern or a picture, and never both. Two times {@code null} removes the cover. */
    public void coverWith(CoverPattern pattern, UUID pictureId) {
        coverPattern = pattern;
        coverPictureId = pictureId;
        markAsChanged();
    }

    /** Also when only the things in it changed, so the collection that was used last comes first. */
    public void markAsChanged() {
        changedAt = Instant.now();
    }

    /** From now on, no search finds the collection. The things in it stay where they are. */
    public void moveToTrash() {
        deletedAt = Instant.now();
    }
}
