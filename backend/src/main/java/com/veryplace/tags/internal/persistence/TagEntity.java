package com.veryplace.tags.internal.persistence;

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

/** A tag. A user has each name only once, also with other capital letters. */
@Entity
@Table(name = "tags")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TagEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String name;

    @CreationTimestamp
    private Instant createdAt;

    public TagEntity(UUID accountId, String name) {
        this.accountId = accountId;
        this.name = name;
    }

    public void rename(String newName) {
        name = newName;
    }
}
