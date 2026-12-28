package com.veryplace.bookmarks.internal.persistence;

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

    @CreationTimestamp
    private Instant createdAt;

    /** Empty when the bookmark is not in the trash. */
    private Instant deletedAt;
}
