package com.veryplace.bookmarks.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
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
public class BookmarkEntity {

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

    @CreationTimestamp
    private Instant createdAt;

    /** Empty when the bookmark is not in the trash. */
    private Instant deletedAt;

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
