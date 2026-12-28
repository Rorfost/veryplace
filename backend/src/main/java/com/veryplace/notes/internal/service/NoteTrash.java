package com.veryplace.notes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** The deleted notes. Deletes them for good after their time in the trash. */
@Service
class NoteTrash extends TableTrash {

    private static final String OLD_NOTES = "delete-old-notes";

    /** The title, or the first words of the text. */
    private static final String NAME = """
            COALESCE(title, NULLIF(btrim(regexp_replace(left(text, 100), '[[:space:]]+', ' ', 'g')), ''))""";

    private static final int AT_ONCE = 1000;

    private final NoteRepository notes;
    private final DueWork dueWork;

    NoteTrash(JdbcClient jdbc, NoteRepository notes, DueWork dueWork) {
        super(jdbc, TrashKind.NOTE, "notes", NAME);
        this.notes = notes;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_NOTES)
    public void deleteOldNotes() {
        dueWork.run(
                OLD_NOTES,
                notes.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE),
                noteId -> notes.deleteOldInTheTrash(noteId, TrashTime.oldestDeletion()));
    }
}
