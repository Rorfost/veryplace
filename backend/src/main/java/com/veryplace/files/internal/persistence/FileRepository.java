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

    /** Also a file of somebody else. Only {@link com.veryplace.access.AccessService} decides who gets it. */
    @Query("SELECT f FROM FileEntity f WHERE f.id = :id")
    Optional<FileEntity> findOfAnybody(UUID id);

    @Query("SELECT f FROM FileEntity f WHERE f.accountId = :accountId ORDER BY f.id DESC")
    List<FileEntity> findNewest(UUID accountId, Limit limit);

    @Query("SELECT f FROM FileEntity f WHERE f.accountId = :accountId AND f.id < :id ORDER BY f.id DESC")
    List<FileEntity> findOlderThan(UUID accountId, UUID id, Limit limit);

    /** Lets only one transaction at a time add a file. The lock ends with the transaction. */
    @NativeQuery("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('files', 0))")
    int lockUploads();

    /** The own ones among these files. Call {@link #lockUploads} before you copy them. */
    List<FileEntity> findByAccountIdAndIdIn(UUID accountId, Collection<UUID> ids);

    /** Says if a file of anybody uses the same content, also one in the trash. Call {@link #lockUploads} before. */
    @NativeQuery("SELECT EXISTS (SELECT 1 FROM files WHERE storage_key = :storageKey AND id <> :id)")
    boolean isContentUsedByOthers(String storageKey, UUID id);

    /**
     * Everything that this person uploaded, also into collections of others. Deleted files count too, or somebody could
     * upload and delete the whole day. An upload that failed does not count, and a copy is not an upload.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM (
                SELECT size_bytes FROM files
                WHERE (added_by = :accountId OR (account_id = :accountId AND added_by IS NULL))
                    AND created_at > :since
                    AND NOT is_copy
                    AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
                UNION ALL
                SELECT size_bytes FROM deleted_uploads WHERE account_id = :accountId AND created_at > :since
            ) AS uploads
            """)
    long countUploadedBytes(UUID accountId, Instant since, Instant failedBefore);

    /**
     * The space that the files of all users take, also in the trash. The content of a copy is there only once.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM (
                SELECT DISTINCT ON (storage_key) size_bytes FROM files
                WHERE uploaded_at IS NOT NULL OR created_at > :failedBefore
            ) AS contents
            """)
    long countBytes(Instant failedBefore);

    /**
     * The same for one user. A file that its owner deleted forever does not count, also when the storage still has it.
     *
     * @param oldestDeletion the time in the trash is over for a file that was deleted before this
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE account_id = :accountId
                AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
                AND (deleted_at IS NULL OR deleted_at >= :oldestDeletion)
            """)
    long countBytesOf(UUID accountId, Instant failedBefore, Instant oldestDeletion);

    /** The part of {@link #countBytesOf} that this other person uploaded into collections of the owner. */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE added_by = :personId
                AND account_id = :accountId
                AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
                AND (deleted_at IS NULL OR deleted_at >= :oldestDeletion)
            """)
    long countBytesFrom(UUID personId, UUID accountId, Instant failedBefore, Instant oldestDeletion);

    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE account_id = :accountId AND deleted_at >= :oldestDeletion
            """)
    long countBytesInTheTrashOf(UUID accountId, Instant oldestDeletion);

    /**
     * The files and the space of each of these users.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT account_id AS "accountId",
                count(*) FILTER (WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL AND NOT is_waiting AND NOT is_part)
                    AS "files",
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

    /** The same for many files at once. A file without any such link is missing. */
    @NativeQuery("""
            SELECT f.id AS "fileId", other.shared_item_id AS "linkId", FALSE AS "isBlockedForever"
            FROM files f JOIN files other ON other.sha256 = f.sha256 AND other.shared_item_id IS NOT NULL
            WHERE f.id IN :fileIds
            UNION
            SELECT f.id, b.shared_item_id, b.is_forever
            FROM files f JOIN blocked_files b ON b.sha256 = f.sha256
            WHERE f.id IN :fileIds
            """)
    List<FileWithLink> findLinksWithContentOf(Collection<UUID> fileIds);

    /** Says if we blocked this content, and its link is gone together with the account of the owner. */
    @NativeQuery("SELECT EXISTS (SELECT 1 FROM blocked_files WHERE sha256 = :sha256 AND is_forever)")
    boolean isBlockedForever(byte[] sha256);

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

    /** Does nothing when the file is not in the trash, or when its time there is over. */
    @Modifying
    @NativeQuery("""
            UPDATE files SET deleted_at = NULL
            WHERE id = :id AND account_id = :accountId AND deleted_at >= :oldestDeletion
            """)
    void takeOutOfTrash(UUID id, UUID accountId, Instant oldestDeletion);

    /** The files that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM files WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** Other changes to this file wait until our transaction ends, and we wait for the ones that run already. */
    @NativeQuery("SELECT * FROM files WHERE id = :id AND deleted_at < :deletedBefore FOR UPDATE")
    Optional<FileEntity> findAndLockOldInTheTrash(UUID id, Instant deletedBefore);

    /** Delete its content first when no other file uses it, because only the row knows the key. */
    @Modifying
    @NativeQuery("DELETE FROM files WHERE id = :id")
    void deleteForGood(UUID id);

    /** Call it before {@link #deleteForGood}. Does nothing for a copy, or when the upload was before this time. */
    @Modifying
    @NativeQuery("""
            INSERT INTO deleted_uploads (account_id, size_bytes, created_at)
            SELECT COALESCE(added_by, account_id), size_bytes, created_at FROM files
            WHERE id = :id AND created_at > :since AND NOT is_copy
            """)
    void rememberUpload(UUID id, Instant since);

    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM deleted_uploads WHERE created_at < :time")
    void forgetUploadsBefore(Instant time);

    /** Nobody can share the same content again as long as this link is blocked, also after the file is gone. */
    @Modifying
    @NativeQuery("INSERT INTO blocked_files (shared_item_id, sha256) VALUES (:sharedItemId, :sha256)")
    void rememberBlocked(UUID sharedItemId, byte[] sha256);

    /** For files that are not remembered yet. Then nobody can share the same content again, also without the link. */
    @Modifying
    @NativeQuery("""
            INSERT INTO blocked_files (shared_item_id, sha256, is_forever)
            SELECT shared_item_id, sha256, TRUE FROM files WHERE shared_item_id IN :sharedItemIds
            ON CONFLICT (shared_item_id) DO NOTHING
            """)
    void rememberBlockedForever(Collection<UUID> sharedItemIds);

    /** For files that were gone before their link. */
    @Modifying
    @NativeQuery("UPDATE blocked_files SET is_forever = TRUE WHERE shared_item_id IN :sharedItemIds")
    void blockForever(Collection<UUID> sharedItemIds);

    /**
     * The same as "Delete forever" for all files of a user, also for an upload that is still on its way. The next job
     * deletes them.
     */
    @Modifying
    @NativeQuery("""
            UPDATE files
            SET deleted_at = to_timestamp(0), is_waiting = FALSE, uploaded_at = COALESCE(uploaded_at, created_at), shared_item_id = NULL
            WHERE account_id = :accountId
            """)
    void deleteAllForever(UUID accountId);

    /** Files that wait for their owner. In no order. */
    @NativeQuery("SELECT * FROM files WHERE id IN :ids AND is_waiting AND uploaded_at IS NOT NULL")
    List<FileEntity> findWaiting(Collection<UUID> ids);

    /** From now on, it is a file like all others. Returns 0 when it does not wait any more. */
    @Modifying
    @NativeQuery("UPDATE files SET is_waiting = FALSE WHERE id = :id AND account_id = :accountId AND is_waiting")
    int keepWaiting(UUID id, UUID accountId);

    /** The next job deletes them. Nobody can bring them back. */
    @Modifying
    @NativeQuery("""
            UPDATE files SET is_waiting = FALSE, deleted_at = to_timestamp(0)
            WHERE id IN :ids AND account_id = :accountId AND is_waiting
            """)
    void refuseWaiting(Collection<UUID> ids, UUID accountId);

    /** The same for everything that waited too long, or whose collection is gone. */
    @Modifying
    @Transactional
    @NativeQuery("""
            UPDATE files SET is_waiting = FALSE, deleted_at = to_timestamp(0)
            WHERE is_waiting AND uploaded_at IS NOT NULL AND created_at < :sentBefore
            """)
    void refuseWaitingFrom(Instant sentBefore);

    /** Pictures inside of something else, such as a note. In no order. */
    @NativeQuery("""
            SELECT * FROM files
            WHERE id IN :ids AND account_id = :accountId AND is_part AND uploaded_at IS NOT NULL AND deleted_at IS NULL
            """)
    List<FileEntity> findParts(Collection<UUID> ids, UUID accountId);

    /** For the job that looks for unused ones. In the order of the IDs. */
    @NativeQuery("""
            SELECT id FROM files
            WHERE is_part AND id > :after AND created_at < :savedBefore AND deleted_at IS NULL
            ORDER BY id LIMIT :max
            """)
    List<UUID> findPartsAfter(UUID after, Instant savedBefore, int max);

    /** The next job deletes them. Nobody can bring them back. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE files SET deleted_at = to_timestamp(0) WHERE id IN :ids AND is_part")
    void deleteParts(Collection<UUID> ids);

    /** The files stay with their owners, but nothing says anymore who uploaded them. */
    @Modifying
    @NativeQuery("UPDATE files SET added_by = :somebody WHERE added_by = :personId")
    void forgetUploader(UUID personId, UUID somebody);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
