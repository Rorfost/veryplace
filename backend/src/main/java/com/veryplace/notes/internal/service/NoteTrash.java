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
import org.springframework.context.ApplicationEventPublisher;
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

    NoteTrash(
            JdbcClient jdbc,
            ApplicationEventPublisher events,
            TransactionOperations transactions,
            NoteRepository notes,
            SharingService sharing,
            DueWork dueWork) {

        super(jdbc, events, transactions, TrashKind.NOTE, "notes", NAME);
        this.notes = notes;
        this.sharing = sharing;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_NOTES)
    public void deleteOldNotes() {
        dueWork.run(OLD_NOTES, notes.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE), this::deleteAfterItsTime);
    }

    @Override
    protected void afterDelete(UUID accountId, List<UUID> noteIds) {
        sharing.deleteLinksTo(accountId, noteIds);
    }
}
