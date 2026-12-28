package com.veryplace.trash.internal.web;

import com.veryplace.ownership.PrivateItem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A deleted note. TrashTests tries the same with every other kind. */
@TestComponent
public class TrashedNoteItem implements PrivateItem {

    private final JdbcClient jdbc;

    TrashedNoteItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/trash/{kind}/{itemId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID noteId = jdbc.sql("""
                        INSERT INTO notes (id, account_id, title, content, text, deleted_at)
                        VALUES (uuidv7(), ?, 'Trip', '{}', '', now()) RETURNING id
                        """).param(ownerId).query(UUID.class).single();

        return "/api/v1/trash/NOTE/" + noteId;
    }

    @Override
    public Optional<String> findSaved(String address) {
        UUID noteId = UUID.fromString(address.substring(address.lastIndexOf('/') + 1));

        return jdbc.sql("SELECT CAST(notes AS TEXT) FROM notes WHERE id = ?")
                .param(noteId)
                .query(String.class)
                .optional();
    }
}
