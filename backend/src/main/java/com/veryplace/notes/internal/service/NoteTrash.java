package com.veryplace.notes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notes.internal.persistence.NoteRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Deletes notes for good after their time in the trash. */
@Service
@RequiredArgsConstructor
class NoteTrash {

    private static final String OLD_NOTES = "delete-old-notes";

    /** For this time, the owner can take a note out of the trash. */
    private static final Duration TIME_IN_THE_TRASH = Duration.ofDays(30);

    private static final int AT_ONCE = 1000;

    private final NoteRepository notes;
    private final DueWork dueWork;

    @BackgroundJob(OLD_NOTES)
    public void deleteOldNotes() {
        dueWork.run(
                OLD_NOTES,
                notes.findOldInTheTrash(endOfTheTrash(), AT_ONCE),
                noteId -> notes.deleteOldInTheTrash(noteId, endOfTheTrash()));
    }

    /** A note that went into the trash before this time is gone for its owner. */
    static Instant endOfTheTrash() {
        return Instant.now().minus(TIME_IN_THE_TRASH);
    }
}
