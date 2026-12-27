package com.veryplace.notes.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.notes.NoteStatistics;
import com.veryplace.notes.UserNoteNumbers;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NoteTrashTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    NoteTrash trash;

    @Autowired
    NoteStatistics statistics;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Test
    void deletesANoteAfter30Days() {
        UUID old = insert("30 days 1 minute");
        UUID almostOld = insert("29 days 23 hours");
        UUID normal = insert(null);
        jdbc.sql("UPDATE notes SET created_at = now() - INTERVAL '3 years', changed_at = created_at WHERE id = ?")
                .param(normal)
                .update();

        trash.deleteOldNotes();

        assertThat(exists(old)).isFalse();
        assertThat(exists(almostOld)).isTrue();
        assertThat(exists(normal)).isTrue();
    }

    @Test
    void keepsANoteThatTheOwnerTakesOutAtTheLastMoment() {
        UUID note = insert("31 days");

        // The owner was faster, but the change is not complete when the job starts.
        CompletableFuture<Void> job = transaction.execute(_ -> {
            jdbc.sql("UPDATE notes SET deleted_at = NULL WHERE id = ?")
                    .param(note)
                    .update();

            CompletableFuture<Void> started = CompletableFuture.runAsync(trash::deleteOldNotes);
            await().until(this::someoneWaits);

            return started;
        });
        job.join();

        assertThat(exists(note)).isTrue();
    }

    @Test
    void countsTheNotesOfOneUser() {
        UUID owner = UUID.randomUUID();
        insert(owner, null);
        insert(owner, null);
        insert(owner, "1 day");

        assertThat(statistics.countOf(owner)).isEqualTo(new UserNoteNumbers(2, 1));
        assertThat(statistics.countOf(UUID.randomUUID())).isEqualTo(new UserNoteNumbers(0, 0));
    }

    /** True when the job waits for a row that another transaction changed. */
    private boolean someoneWaits() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)")
                .query(Boolean.class)
                .single();
    }

    private UUID insert(String timeInTheTrash) {
        return insert(OWNER, timeInTheTrash);
    }

    /** @param timeInTheTrash {@code null} for a note that is not in the trash */
    private UUID insert(UUID owner, String timeInTheTrash) {
        return jdbc.sql("""
                        INSERT INTO notes (account_id, content, text, deleted_at)
                        VALUES (:owner, '{}', '', now() - CAST(:time AS INTERVAL)) RETURNING id
                        """)
                .param("owner", owner)
                .param("time", timeInTheTrash)
                .query(UUID.class)
                .single();
    }

    private boolean exists(UUID note) {
        return jdbc.sql("SELECT count(*) FROM notes WHERE id = ?")
                        .param(note)
                        .query(Long.class)
                        .single()
                == 1;
    }
}
