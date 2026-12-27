package com.veryplace.files.internal.persistence;

import com.veryplace.files.FileTotals;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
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

    /**
     * The files and the space of each of these users.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT account_id AS "accountId",
                count(*) FILTER (WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL) AS "files",
                CAST(SUM(size_bytes) AS BIGINT) AS "usedBytes"
            FROM files
            WHERE account_id IN :accountIds AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
            GROUP BY account_id
            """)
    List<FileTotals> countTotals(Collection<UUID> accountIds, Instant failedBefore);

    /** The users whose files take the most space, also in the trash. */
    @NativeQuery("""
            SELECT account_id FROM files
            WHERE uploaded_at IS NOT NULL OR created_at > :failedBefore
            GROUP BY account_id
            ORDER BY SUM(size_bytes) DESC, account_id
            LIMIT :max
            """)
    List<UUID> findLargestOwners(Instant failedBefore, int max);

    @NativeQuery("SELECT count(*) FROM files WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    @NativeQuery("SELECT count(*) FROM files WHERE deleted_at IS NOT NULL")
    long countInTheTrash();

    @NativeQuery("SELECT COALESCE(SUM(size_bytes), 0) FROM files WHERE deleted_at IS NOT NULL")
    long countBytesInTheTrash();

    /** Everything that PostgreSQL saves for the whole app. */
    @NativeQuery("SELECT pg_database_size(current_database())")
    long countBytesOfTheDatabase();

    /** The links of all users to files with this content, also of files in the trash and of blocked files after it. */
    @NativeQuery("""
            SELECT shared_item_id FROM files WHERE sha256 = :sha256 AND shared_item_id IS NOT NULL
            UNION
            SELECT shared_item_id FROM blocked_files WHERE sha256 = :sha256
            """)
    List<UUID> findLinksWithContent(byte[] sha256);

    /** From now on, the owner sees the file. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE files SET uploaded_at = :now WHERE id = :id")
    void markAsUploaded(UUID id, Instant now);

    /** The oldest uploads that never arrived. */
    @NativeQuery("""
            SELECT id FROM files WHERE uploaded_at IS NULL AND created_at < :startedBefore
            ORDER BY created_at LIMIT :max
            """)
    List<UUID> findFailedUploads(Instant startedBefore, int max);

    @NativeQuery("SELECT * FROM files WHERE id = :id AND uploaded_at IS NULL")
    Optional<FileEntity> findUnfinished(UUID id);

    /** Only for a file that never arrived. Delete its content first, because only the row knows the key. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM files WHERE id = :id AND uploaded_at IS NULL")
    void deleteUnfinished(UUID id);

    /** The files that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM files WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** Other changes to this file wait until our transaction ends, and we wait for the ones that run already. */
    @NativeQuery("SELECT * FROM files WHERE id = :id AND deleted_at < :deletedBefore FOR UPDATE")
    Optional<FileEntity> findAndLockOldInTheTrash(UUID id, Instant deletedBefore);

    /** Delete its content first, because only the row knows the key. */
    @Modifying
    @NativeQuery("DELETE FROM files WHERE id = :id")
    void deleteForGood(UUID id);

    /** Nobody can share the same content again as long as this link is blocked, also after the file is gone. */
    @Modifying
    @NativeQuery("INSERT INTO blocked_files (shared_item_id, sha256) VALUES (:sharedItemId, :sha256)")
    void rememberBlocked(UUID sharedItemId, byte[] sha256);
}
