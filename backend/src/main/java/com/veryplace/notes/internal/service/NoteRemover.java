package com.veryplace.notes.internal.service;

import com.veryplace.account.TableRemover;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the old versions together with their notes. */
@Component
class NoteRemover extends TableRemover {

    NoteRemover(JdbcClient jdbc) {
        super(jdbc, "notes", "note_folders");
    }

    /** What this person wrote in the notes of others stays there, but nothing says anymore who it was. */
    @Override
    public void removeAll(UUID accountId) {
        super.removeAll(accountId);

        forgetPerson(accountId, "notes", "written_by");
        forgetPerson(accountId, "note_versions", "written_by");
    }
}
