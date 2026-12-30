package com.veryplace.files.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import com.veryplace.account.AccountDataRemover;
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
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;

/**
 * A file of a user. Its content is in the storage, under {@link #getStorageKey}.
 *
 * <p>Searches find only complete files that are not in the trash and that the owner has kept, so nobody can forget this condition. To reach the
 * others, write the SQL yourself, with {@code nativeQuery = true}.
 */
@Entity
@Table(name = "files")
@SQLRestriction("uploaded_at IS NOT NULL AND deleted_at IS NULL AND NOT is_waiting AND NOT is_part")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FileEntity implements OwnedThing {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false)
    private String storageKey;

    @Column(nullable = false)
    private String name;

    /** What the browser said. Never trust it. */
    @Column(nullable = false)
    private String contentType;

    private long sizeBytes;

    @Column(nullable = false)
    private byte[] sha256;

    @Column(nullable = false)
    private Instant createdAt;

    /** Empty while the content is on its way to the storage. */
    private Instant uploadedAt;

    /** Empty when the file is not in the trash. */
    private Instant deletedAt;

    /** The link to this file. Empty when the file is private. It stays while the file is in the trash. */
    private UUID sharedItemId;

    /** Who uploaded it into a collection of the owner. Empty for the owner. */
    private UUID addedBy;

    /** Made out of another file, and both use the same content in the storage. */
    @Column(nullable = false)
    private boolean isCopy;

    /** Somebody sent it for a collection of the owner, and the owner has not kept it yet. */
    @Column(nullable = false)
    private boolean isWaiting;

    /** A picture inside of something else, such as a note. */
    @Column(nullable = false)
    private boolean isPart;

    /** @param uploaderId who sends the content. Somebody else than the owner only for a collection of the owner */
    public FileEntity(
            UUID accountId,
            UUID uploaderId,
            FileKey storageKey,
            String name,
            String contentType,
            long sizeBytes,
            byte[] sha256) {

        this.accountId = accountId;
        this.addedBy = uploaderId.equals(accountId) ? null : uploaderId;
        this.storageKey = storageKey.value();
        this.name = name;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.createdAt = Instant.now();
    }

    /** It is complete at once, because the content is in the storage already. */
    public static FileEntity copyOf(FileEntity original, UUID accountId, UUID addedBy) {
        FileEntity copy = new FileEntity(
                accountId,
                addedBy,
                original.getStorageKey(),
                original.name,
                original.contentType,
                original.sizeBytes,
                original.sha256);
        copy.isCopy = true;
        copy.isPart = original.isPart;
        copy.uploadedAt = copy.createdAt;

        return copy;
    }

    /** From now on, only the list of waiting things has it. Call it before the file is saved. */
    public FileEntity thatWaits() {
        isWaiting = true;

        return this;
    }

    /** From now on, only {@link com.veryplace.files.PartPictures} finds it. Call it before the file is saved. */
    public FileEntity asPart() {
        isPart = true;

        return this;
    }

    public boolean isFromOther() {
        return addedBy != null;
    }

    /** Somebody without an account sent it, or the person left. */
    public boolean isFromGuest() {
        return AccountDataRemover.SOMEBODY_WHO_LEFT.equals(addedBy);
    }

    public UUID getUploaderId() {
        return isFromOther() ? addedBy : accountId;
    }

    public FileKey getStorageKey() {
        return new FileKey(storageKey);
    }

    @Override
    public AccessKind accessKind() {
        return AccessKind.FILE;
    }

    public void rename(String newName) {
        name = newName;
    }

    /** @param itemId {@code null} when the file has no link any more */
    public void share(UUID itemId) {
        sharedItemId = itemId;
    }

    /** From now on, no search finds the file, so its link stops too. Its content stays in the storage. */
    public void moveToTrash() {
        deletedAt = Instant.now();
    }
}
