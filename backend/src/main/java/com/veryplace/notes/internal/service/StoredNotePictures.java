package com.veryplace.notes.internal.service;

import com.veryplace.common.ItemsDeleted;
import com.veryplace.files.PartPictures;
import com.veryplace.files.PictureUsers;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NotePictureRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Which pictures a note has. It asks nobody for rights, because the modules that decide about rights need this too. {@link
 * NotePictures} is for people.
 */
@Service
@RequiredArgsConstructor
class StoredNotePictures implements PictureUsers {

    private final NotePictureRepository inNotes;
    private final PartPictures pictures;

    /**
     * Call it after each new text. Only the owner can take a picture from one note into another one, because it could be from
     * a note that the writer cannot see.
     */
    void keepAfterWriting(NoteEntity note, UUID writerId, String content) {
        Set<UUID> pictureIds = NoteContent.findPictures(content);

        if (!pictureIds.isEmpty() && writerId.equals(note.getAccountId())) {
            inNotes.addFromOtherNotes(note.getId(), writerId, pictureIds);
        }
    }

    /** Gives a copy of a note its own pictures. Call it in the transaction that makes the copy. */
    void copy(UUID ownerId, UUID noteId, UUID accountId, UUID copyId) {
        String content = inNotes.findContent(copyId);
        Set<UUID> pictureIds = new HashSet<>(NoteContent.findPictures(content));

        if (pictureIds.isEmpty()) {
            return;
        }

        pictureIds.retainAll(inNotes.findIn(noteId));
        Map<UUID, UUID> copies = pictures.copy(ownerId, pictureIds, accountId);

        for (Map.Entry<UUID, UUID> picture : copies.entrySet()) {
            inNotes.add(copyId, picture.getValue());
            content = content.replace(
                    picture.getKey().toString(), picture.getValue().toString());
        }

        inNotes.changeContent(copyId, content);
    }

    /** Every picture of a note, for the export. */
    Set<UUID> findIn(UUID noteId) {
        return inNotes.findIn(noteId);
    }

    Optional<byte[]> openForExport(UUID ownerId, UUID pictureId) {
        return pictures.open(ownerId, pictureId, ownerId);
    }

    @Override
    public Set<UUID> findUsed(Collection<UUID> pictureIds) {
        return inNotes.findUsed(pictureIds);
    }

    @EventListener
    void forget(ItemsDeleted deleted) {
        inNotes.forget(deleted.itemIds());
    }
}
