package com.veryplace.notes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.sharing.SharingService;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted notes. Deletes them for good after their time in the trash, together with their links. */
@Service
class NoteTrash extends TableTrash {

    private static final String OLD_NOTES = "delete-old-notes";

    /** The title, or the first words of the text. */
    static final String NAME = """
            COALESCE(title, NULLIF(btrim(regexp_replace(left(text, 100), '[[:space:]]+', ' ', 'g')), ''))""";

    private static final int AT_ONCE = 1000;

    private final NoteRepository notes;
    private final SharingService sharing;
    private final DueWork dueWork;
    private final TransactionOperations transactions;

    NoteTrash(
            JdbcClient jdbc,
            NoteRepository notes,
            SharingService sharing,
            DueWork dueWork,
            TransactionOperations transactions) {

        super(jdbc, TrashKind.NOTE, "notes", NAME);
        this.notes = notes;
        this.sharing = sharing;
        this.dueWork = dueWork;
        this.transactions = transactions;
    }

    @BackgroundJob(OLD_NOTES)
    public void deleteOldNotes() {
        dueWork.run(OLD_NOTES, notes.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE), this::deleteOldNote);
    }

    private void deleteOldNote(UUID noteId) {
        transactions.executeWithoutResult(_ -> notes.deleteOldInTheTrash(noteId, TrashTime.oldestDeletion())
                .ifPresent(accountId -> afterDelete(accountId, List.of(noteId))));
    }

    @Override
    protected void afterDelete(UUID accountId, List<UUID> noteIds) {
        sharing.deleteLinksTo(accountId, noteIds);
    }
}
