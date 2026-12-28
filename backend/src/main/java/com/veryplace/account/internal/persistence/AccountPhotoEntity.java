package com.veryplace.account.internal.persistence;

import com.veryplace.storage.FileKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/** A profile photo. The account that has the same {@code photoId} uses it. Without one, a job deletes the photo. */
@Entity
@Table(name = "account_photos")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountPhotoEntity {

    /** Completely random, so nobody can guess the address of a photo. */
    @Id
    @UuidGenerator(style = UuidGenerator.Style.RANDOM)
    private UUID id;

    @Column(nullable = false)
    private String storageKey;

    private int sizeBytes;

    @Column(nullable = false)
    private Instant createdAt;

    public AccountPhotoEntity(FileKey storageKey, int sizeBytes) {
        this.storageKey = storageKey.value();
        this.sizeBytes = sizeBytes;
        this.createdAt = Instant.now();
    }

    public FileKey getStorageKey() {
        return new FileKey(storageKey);
    }
}
