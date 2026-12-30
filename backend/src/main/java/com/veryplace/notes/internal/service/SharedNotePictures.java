package com.veryplace.notes.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Pictures for visitors who opened a note with a link, or a collection that has the note. */
@Service
@RequiredArgsConstructor
public class SharedNotePictures {

    private final SharedVisits visits;
    private final VisibleThings things;
    private final NotePictures pictures;

    /** Do not call it inside a transaction, because the content comes from the storage. */
    public byte[] open(String pictureKey, UUID noteId, UUID pictureId) {
        Visit visit = visits.checkPictures(pictureKey);

        boolean canSee = switch (visit.kind()) {
            case NOTE -> visit.contentId().equals(noteId);
            case COLLECTION -> things.canVisitorsSee(visit.contentId(), ThingKind.NOTE, noteId);
            default -> false;
        };

        if (!canSee) {
            throw new PictureNotFoundException();
        }

        return pictures.openForVisitor(visit.ownerId(), noteId, pictureId);
    }
}
