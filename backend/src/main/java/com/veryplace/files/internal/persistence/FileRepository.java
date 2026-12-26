package com.veryplace.files.internal.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds only complete files that are not in the trash. See {@link FileEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface FileRepository extends JpaRepository<FileEntity, UUID> {

    /** Use it for everything that only the owner may see. */
    Optional<FileEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** For everything that only the owner may change. Other changes to this file wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FileEntity f WHERE f.id = :id AND f.accountId = :accountId")
    Optional<FileEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /** For visitors. The sharing service checks if they may see the file. */
    Optional<FileEntity> findBySharedItemId(UUID sharedItemId);

    @Query("SELECT f FROM FileEntity f WHERE f.accountId = :accountId ORDER BY f.id DESC")
    List<FileEntity> findNewest(UUID accountId, Limit limit);

    @Query("SELECT f FROM FileEntity f WHERE f.accountId = :accountId AND f.id < :id ORDER BY f.id DESC")
    List<FileEntity> findOlderThan(UUID accountId, UUID id, Limit limit);

    /** Lets only one transaction at a time add a file. The lock ends with the transaction. */
    @NativeQuery("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('files', 0))")
    int lockUploads();

    /**
     * Files in the trash count too, or somebody could upload and delete the whole day. An upload that failed does not
     * count.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE account_id = :accountId
                AND created_at > :since
                AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
            """)
    long countUploadedBytes(UUID accountId, Instant since, Instant failedBefore);

    /**
     * The space that the files of all users take, also in the trash.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE uploaded_at IS NOT NULL OR created_at > :failedBefore
            """)
    long countBytes(Instant failedBefore);

    /** The same for one user. */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE account_id = :accountId AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
            """)
    long countBytesOf(UUID accountId, Instant failedBefore);

    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files WHERE account_id = :accountId AND deleted_at IS NOT NULL
            """)
    long countBytesInTheTrashOf(UUID accountId);

    /** Everything that PostgreSQL saves for the whole app. */
    @NativeQuery("SELECT pg_database_size(current_database())")
    long countBytesOfTheDatabase();

    /** The links of all users to files with this content, also of files in the trash. */
    @NativeQuery("SELECT shared_item_id FROM files WHERE sha256 = :sha256 AND shared_item_id IS NOT NULL")
    List<UUID> findLinksWithContent(byte[] sha256);

    /** From now on, the owner sees the file. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE files SET uploaded_at = :now WHERE id = :id")
    void markAsUploaded(UUID id, Instant now);

    /** Only for a file that never arrived. Delete its content first, because only the row knows the key. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM files WHERE id = :id AND uploaded_at IS NULL")
    void deleteUnfinished(UUID id);
}
