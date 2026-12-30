package com.veryplace.notes.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.ThingKind;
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

    private final SharingService sharing;

    NoteThings(JdbcClient jdbc, SharingService sharing) {
        super(jdbc, ThingKind.NOTE, "notes", THINGS);

        this.sharing = sharing;
    }

    @Override
    @Transactional
    public void copy(UUID accountId, UUID noteId, UUID ownerId, Consumer<UUID> afterCopy) {
        copyRow(COPY, accountId, noteId, ownerId, afterCopy);
    }

    /** VeryPlace stopped the own link of the note, so the same note must not come back in a collection. */
    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> noteIds) {
        return sharing.findLinksTo(ownerId, noteIds).entrySet().stream()
                .filter(link -> link.getValue().status() == SharedItemStatus.BLOCKED)
                .collect(Collectors.toMap(Map.Entry::getKey, _ -> HiddenReason.BLOCKED));
    }
}
