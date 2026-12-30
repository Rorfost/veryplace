package com.veryplace.bookmarks.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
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
 * A website that a user wants to find again.
 *
 * <p>Searches find only bookmarks that are not in the trash, so nobody can forget this condition. To reach the others,
 * write the SQL yourself, with {@code nativeQuery = true}.
 */
@Entity
@Table(name = "bookmarks")
@SQLRestriction("deleted_at IS NULL")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookmarkEntity implements OwnedThing {

    /** Much longer than a visit takes. So the page does not wait forever when our server stops in the middle. */
    private static final Duration LONGEST_LOOKUP = Duration.ofMinutes(1);

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String url;

    /** Empty when we know none. Then the user sees the name of the website. */
    private String title;

    /** Plain text. Empty when there is nothing more to say. */
    private String description;

    @Getter(AccessLevel.NONE)
    private Instant lookingUpSince;

    /** The tags belong to the module {@code tags}. Read for a whole page of bookmarks at once. */
    @ElementCollection(fetch = FetchType.EAGER)
    @BatchSize(size = BookmarkList.PAGE_SIZE)
    @CollectionTable(name = "bookmark_tags", joinColumns = @JoinColumn(name = "bookmark_id"))
    @Column(name = "tag_id")
    private Set<UUID> tagIds = new HashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    /** Empty when the bookmark is not in the trash. */
    private Instant deletedAt;

    /** Somebody else saved it in a collection of the owner. Then the owner can have the same website a second time. */
    private boolean addedByOther;

    /** For a bookmark that somebody else saves for the owner. The own ones come from SQL. */
    public static BookmarkEntity fromOther(UUID ownerId, String url, String title, String description) {
        BookmarkEntity bookmark = new BookmarkEntity();
        bookmark.accountId = ownerId;
        bookmark.url = url;
        bookmark.title = title;
        bookmark.description = description;
        bookmark.addedByOther = true;

        return bookmark;
    }

    @Override
    public AccessKind accessKind() {
        return AccessKind.BOOKMARK;
    }

    public void changeUrl(String newUrl) {
        url = newUrl;
    }

    /** @param newTitle {@code null} removes it */
    public void rename(String newTitle) {
        title = newTitle;
    }

    /** @param newDescription {@code null} removes it */
    public void describe(String newDescription) {
        description = newDescription;
    }

    /** @param newTagIds tags of the same user */
    public void changeTags(Set<UUID> newTagIds) {
        tagIds.retainAll(newTagIds);
        tagIds.addAll(newTagIds);
    }

    public void startLookup() {
        lookingUpSince = Instant.now();
    }

    /** True while we ask the website for its title. */
    public boolean isLookingUp() {
        return lookingUpSince != null && lookingUpSince.isAfter(Instant.now().minus(LONGEST_LOOKUP));
    }

    /** Fills only what is empty, because the words of the user are more important than the ones of the website. */
    public void finishLookup(String foundTitle, String foundDescription) {
        lookingUpSince = null;

        if (title == null) {
            title = foundTitle;
        }

        if (description == null) {
            description = foundDescription;
        }
    }

    /** From now on, no search finds the bookmark. */
    public void moveToTrash() {
        deletedAt = Instant.now();
    }
}
