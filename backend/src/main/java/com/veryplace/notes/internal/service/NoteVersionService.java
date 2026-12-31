package com.veryplace.notes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.notes.internal.persistence.NoteVersion;
import com.veryplace.notes.internal.persistence.NoteVersionRepository;
import com.veryplace.notes.internal.persistence.OldNoteText;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The older texts of a note, only for its owner. They can hold something that the owner deleted on purpose, also from the
 * time before other people could open the note.
 */
@Service
@RequiredArgsConstructor
public class NoteVersionService {

    public static final int MAX_VERSIONS = 50;

    public static final Duration KEPT_FOR = Duration.ofDays(30);

    /** The website saves about once a second, and nobody needs all of these texts. */
    private static final Duration BETWEEN_TWO = Duration.ofMinutes(10);

    /** Losing less than this is a normal change. */
    private static final int LONG_TEXT = 200;

    private final NoteVersionRepository versions;
    private final NoteRepository notes;

    /**
     * Keeps the text that is there now, if it is worth it. Call it before the new text is written.
     *
     * @param next {@code null} when only the title changes
     */
    void keepBefore(NoteEntity note, UUID writerId, NoteContent next) {
        if (!note.isWrittenBy(writerId) || losesMuch(note, next) || versions.isNextOneDue(note.getId(), BETWEEN_TWO)) {
            keep(note, writerId);
        }
    }

    /** Somebody marks everything and types one letter. */
    private static boolean losesMuch(NoteEntity note, NoteContent next) {
        int before = note.getText().length();

        return next != null && before >= LONG_TEXT && next.text().length() < before / 2;
    }

    private void keep(NoteEntity note, UUID writerId) {
        if (note.isBlank()) {
            return;
        }

        versions.add(note.getId(), !note.isWrittenBy(writerId));
        versions.deleteTooMany(note.getId(), MAX_VERSIONS);
    }

    /** The newest is first, and each text has only its start. */
    @Transactional(readOnly = true)
    public List<NoteVersion> findAll(UUID ownerId, UUID noteId) {
        checkOwner(ownerId, noteId);

        return versions.findAll(noteId);
    }

    @Transactional(readOnly = true)
    public OldNoteText find(UUID ownerId, UUID noteId, UUID versionId) {
        checkOwner(ownerId, noteId);

        return versions.find(noteId, versionId).orElseThrow(NoteVersionNotFoundException::new);
    }

    /** The text from now becomes an old version too, so this can be undone. */
    @Transactional
    public NoteEntity bringBack(UUID ownerId, UUID noteId, UUID versionId) {
        NoteEntity note = notes.findAndLockByIdAndAccountId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
        OldNoteText old = versions.find(noteId, versionId).orElseThrow(NoteVersionNotFoundException::new);
        String title = old.version().title();

        if (!note.has(title, old.content())) {
            keep(note, ownerId);
            note.write(ownerId, title, old.content());
        }

        return note;
    }

    @Transactional
    public void delete(UUID ownerId, UUID noteId, UUID versionId) {
        checkOwner(ownerId, noteId);

        if (!versions.delete(noteId, versionId)) {
            throw new NoteVersionNotFoundException();
        }
    }

    /** The note itself stays. */
    @Transactional
    public void deleteAll(UUID ownerId, UUID noteId) {
        checkOwner(ownerId, noteId);

        versions.deleteAll(noteId);
    }

    @BackgroundJob("delete-old-note-versions")
    public void deleteOld() {
        versions.deleteOlderThan(Instant.now().minus(KEPT_FOR));
    }

    private void checkOwner(UUID ownerId, UUID noteId) {
        notes.findByIdAndAccountId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }
}
