package com.veryplace.notes.internal.service;

import com.veryplace.account.TableRemover;
import com.veryplace.notes.internal.persistence.NoteEntity;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the old versions together with their notes. */
@Component
class NoteRemover extends TableRemover {

    private final JdbcClient jdbc;

    NoteRemover(JdbcClient jdbc) {
        super(jdbc, "notes", "note_folders");

        this.jdbc = jdbc;
    }

    /** What this person wrote in the notes of others stays there, but nothing says anymore who it was. */
    @Override
    public void removeAll(UUID accountId) {
        super.removeAll(accountId);

        for (String table : new String[] {"notes", "note_versions"}) {
            jdbc.sql("UPDATE %s SET written_by = ? WHERE written_by = ?".formatted(table))
                    .params(NoteEntity.SOMEBODY_WHO_LEFT, accountId)
                    .update();
        }
    }
}
