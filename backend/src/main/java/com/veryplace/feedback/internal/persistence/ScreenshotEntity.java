package com.veryplace.feedback.internal.persistence;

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

/** A screenshot. The message that has the same {@code screenshotId} uses it. Without one, a job deletes it. */
@Entity
@Table(name = "feedback_screenshots")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ScreenshotEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private String storageKey;

    private int sizeBytes;

    @Column(nullable = false)
    private Instant createdAt;

    public ScreenshotEntity(FileKey storageKey, int sizeBytes) {
        this.storageKey = storageKey.value();
        this.sizeBytes = sizeBytes;
        this.createdAt = Instant.now();
    }

    public FileKey getStorageKey() {
        return new FileKey(storageKey);
    }
}
