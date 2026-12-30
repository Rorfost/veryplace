package com.veryplace.notes.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.NewThing;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.format.NoteWords;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Notes for a collection. */
@Component
class NoteThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, %s AS name, CASE WHEN title IS NOT NULL THEN left(text, %d) END AS text, NULL AS url
            FROM notes
            WHERE deleted_at IS NULL
            """.formatted(NoteTrash.NAME, TEXT_LENGTH);

    /** Without the tags and the old versions, because they are only for the person who wrote the note. */
    private static final String COPY = """
            INSERT INTO notes (account_id, title, content, text, written_by)
            SELECT :ownerId, title, content, text, :accountId FROM notes
            WHERE id = :thingId AND account_id = :accountId AND deleted_at IS NULL
            RETURNING id
            """;

    private final JdbcClient jdbc;
    private final SharingService sharing;
    private final StoredNotePictures pictures;

    NoteThings(JdbcClient jdbc, SharingService sharing, StoredNotePictures pictures) {
        super(jdbc, ThingKind.NOTE, "notes", THINGS);
        this.jdbc = jdbc;

        this.sharing = sharing;
        this.pictures = pictures;
    }

    @Override
    @Transactional
    public void copy(UUID accountId, UUID noteId, UUID ownerId, Consumer<UUID> afterCopy) {
        copyRow(COPY, accountId, noteId, ownerId, copyId -> {
            pictures.copy(accountId, noteId, ownerId, copyId);
            afterCopy.accept(copyId);
        });
    }

    @Override
    public Map<UUID, UUID> save(UUID ownerId, Collection<UUID> noteIds, UUID accountId) {
        Map<UUID, UUID> copies = saveRows("title, content, text", ownerId, noteIds, accountId);
        copies.forEach((noteId, copyId) -> pictures.copy(ownerId, noteId, accountId, copyId));

        return copies;
    }

    @Override
    public UUID make(UUID accountId, NewThing note) {
        NoteContent content = NoteWords.toContent(note.text(), note.format());

        return jdbc.sql("""
                        INSERT INTO notes (account_id, title, content, text)
                        VALUES (:accountId, :title, CAST(:content AS JSONB), :text) RETURNING id
                        """)
                .param("accountId", accountId)
                .param("title", note.title())
                .param("content", content.json())
                .param("text", content.text())
                .query(UUID.class)
                .single();
    }

    /** VeryPlace stopped the own link of the note, so the same note must not come back in a collection. */
    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> noteIds) {
        return sharing.findLinksTo(ownerId, noteIds).entrySet().stream()
                .filter(link -> link.getValue().status() == SharedItemStatus.BLOCKED)
                .collect(Collectors.toMap(Map.Entry::getKey, _ -> HiddenReason.BLOCKED));
    }
}
