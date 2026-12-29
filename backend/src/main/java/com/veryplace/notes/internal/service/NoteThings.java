package com.veryplace.notes.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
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

    private final SharingService sharing;

    NoteThings(JdbcClient jdbc, SharingService sharing) {
        super(jdbc, ThingKind.NOTE, THINGS);

        this.sharing = sharing;
    }

    /** VeryPlace stopped the own link of the note, so the same note must not come back in a collection. */
    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> noteIds) {
        return sharing.findLinksTo(ownerId, noteIds).entrySet().stream()
                .filter(link -> link.getValue().status() == SharedItemStatus.BLOCKED)
                .collect(Collectors.toMap(Map.Entry::getKey, _ -> HiddenReason.BLOCKED));
    }
}
