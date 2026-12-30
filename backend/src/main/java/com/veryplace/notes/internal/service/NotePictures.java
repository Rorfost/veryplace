package com.veryplace.notes.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.files.PartPictures;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.files.SavedPicture;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NotePictureRepository;
import com.veryplace.notes.internal.persistence.NoteRepository;
import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The pictures inside of notes. A picture has no link and no rights of its own: who can see the note can see it, and who can
 * edit the note can add one.
 */
@Service
@RequiredArgsConstructor
public class NotePictures {

    private final NoteRepository notes;
    private final NotePictureRepository inNotes;
    private final PartPictures pictures;
    private final AccessService access;

    /** Takes seconds for a large picture. Do not call it inside a transaction. */
    public SavedPicture add(UUID accountId, UUID noteId, InputStream content) {
        NoteEntity note =
                access.open(accountId, notes.findOfAnybody(noteId), Right.VIEW).orElseThrow(NoteNotFoundException::new);

        // Nothing changes in the note yet. It does when the picture is in its text.
        access.describe(accountId, note).right().mustInclude(Right.EDIT);

        return pictures.save(note.getAccountId(), accountId, content, pictureId -> inNotes.add(noteId, pictureId));
    }

    /** Do not call it inside a transaction, because the content comes from the storage. */
    public byte[] open(UUID accountId, UUID noteId, UUID pictureId) {
        NoteEntity note =
                access.open(accountId, notes.findOfAnybody(noteId), Right.VIEW).orElseThrow(NoteNotFoundException::new);

        // Only the owner has the old versions, and their pictures.
        return open(note, pictureId, accountId, accountId.equals(note.getAccountId()));
    }

    /** For a visitor who opened the note. Check that before. */
    byte[] openForVisitor(UUID ownerId, UUID noteId, UUID pictureId) {
        NoteEntity note = notes.findByIdAndAccountId(noteId, ownerId).orElseThrow(PictureNotFoundException::new);

        return open(note, pictureId, null, false);
    }

    private byte[] open(NoteEntity note, UUID pictureId, UUID viewerId, boolean alsoOld) {
        boolean isHere = inNotes.isIn(note.getId(), pictureId)
                && (alsoOld || NoteContent.findPictures(note.getContent()).contains(pictureId));

        return Optional.of(pictureId)
                .filter(_ -> isHere)
                .flatMap(id -> pictures.open(note.getAccountId(), id, viewerId))
                .orElseThrow(PictureNotFoundException::new);
    }
}
