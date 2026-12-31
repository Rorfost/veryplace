package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.service.NewNote;
import com.veryplace.notes.internal.service.NoteService;
import com.veryplace.ownership.PrivateItem;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Only the owner sees old versions, so this is not a {@link com.veryplace.ownership.SharedPrivateItem}. */
@TestComponent
public class NoteVersionItem implements PrivateItem {

    private final NoteService notes;
    private final JdbcClient jdbc;

    NoteVersionItem(NoteService notes, JdbcClient jdbc) {
        this.notes = notes;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/notes/{noteId}/versions/{versionId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID noteId = UUID.randomUUID();
        notes.create(ownerId, new NewNote(noteId, List.of(), "Trip", NoteContent.EMPTY), null);

        UUID versionId = jdbc.sql("""
                        INSERT INTO note_versions (note_id, title, content, text, written_at, replaced_by_other)
                        VALUES (?, 'Plan', '{"type": "doc"}', '', now(), false) RETURNING id
                        """).param(noteId).query(UUID.class).single();

        return "/api/v1/notes/%s/versions/%s".formatted(noteId, versionId);
    }
}
