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
import org.hibernate.annotations.UuidGenerator;

/** A folder for bookmarks. A user has each name only once, also with other capital letters. */
@Entity
@Table(name = "bookmark_folders")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookmarkFolderEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String name;

    @CreationTimestamp
    private Instant createdAt;

    public BookmarkFolderEntity(UUID accountId, String name) {
        this.accountId = accountId;
        this.name = name;
    }

    public void rename(String newName) {
        name = newName;
    }
}
