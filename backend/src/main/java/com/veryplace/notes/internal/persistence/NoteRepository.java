package com.veryplace.notes.internal.persistence;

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

/**
 * Finds only notes that are not in the trash. See {@link NoteEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface NoteRepository extends JpaRepository<NoteEntity, UUID> {

    /**
     * Saves a new note.
     *
     * @return 0 when this ID exists already, also in the trash or for another user
     */
    @Modifying
    @NativeQuery("""
            INSERT INTO notes (id, account_id, title, content, text)
            VALUES (:id, :accountId, CAST(:title AS TEXT), CAST(:content AS JSONB), :text)
            ON CONFLICT (id) DO NOTHING
            """)
    int insert(UUID id, UUID accountId, String title, String content, String text);

    Optional<NoteEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** For every change. Other changes to this note wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM NoteEntity n WHERE n.id = :id AND n.accountId = :accountId")
    Optional<NoteEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /** Also a note of somebody else. Only {@link com.veryplace.access.AccessService} decides who gets it. */
    @Query("SELECT n FROM NoteEntity n WHERE n.id = :id")
    Optional<NoteEntity> findOfAnybody(UUID id);

    /** The same for a change. Other changes to this note wait until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM NoteEntity n WHERE n.id = :id")
    Optional<NoteEntity> findAndLockOfAnybody(UUID id);

    long countByAccountId(UUID accountId);

    @NativeQuery("SELECT count(*) FROM notes WHERE account_id = :accountId AND deleted_at IS NOT NULL")
    long countInTheTrashOf(UUID accountId);

    /** Does nothing when the note is not in the trash, or when its time there is over. */
    @Modifying
    @NativeQuery("""
            UPDATE notes SET deleted_at = NULL
            WHERE id = :id AND account_id = :accountId AND deleted_at >= :deletedSince
            """)
    void takeOutOfTrash(UUID id, UUID accountId, Instant deletedSince);

    @Modifying
    @NativeQuery("DELETE FROM note_tags WHERE tag_id = :tagId")
    void takeTagOffAllNotes(UUID tagId);

    /** The notes that are in the trash for the longest time. */
    @NativeQuery("SELECT id FROM notes WHERE deleted_at < :deletedBefore ORDER BY deleted_at LIMIT :max")
    List<UUID> findOldInTheTrash(Instant deletedBefore, int max);

    /** For the export. In the order of the IDs, so an item that changes meanwhile never comes two times. */
    @Query("SELECT x FROM NoteEntity x WHERE x.accountId = :accountId AND x.id > :after ORDER BY x.id")
    List<NoteEntity> findAfter(UUID accountId, UUID after, Limit limit);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
