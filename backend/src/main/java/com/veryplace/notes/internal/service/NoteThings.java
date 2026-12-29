package com.veryplace.notes.internal.service;

import com.veryplace.collections.TableThings;
import com.veryplace.collections.ThingKind;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Notes for a collection. */
@Component
class NoteThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, %s AS name, CASE WHEN title IS NOT NULL THEN left(text, %d) END AS text, NULL AS url
            FROM notes
            WHERE deleted_at IS NULL
            """.formatted(NoteTrash.NAME, TEXT_LENGTH);

    NoteThings(JdbcClient jdbc) {
        super(jdbc, ThingKind.NOTE, THINGS);
    }
}
