package com.veryplace.bookmarks.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.bookmarks.BookmarkStatistics;
import com.veryplace.bookmarks.UserBookmarkNumbers;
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
class BookmarkTrashTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    BookmarkTrash trash;

    @Autowired
    BookmarkStatistics statistics;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Test
    void deletesABookmarkAfter30Days() {
        UUID old = insert("30 days 1 minute");
        UUID almostOld = insert("29 days 23 hours");
        UUID normal = insert(null);
        jdbc.sql("UPDATE bookmarks SET created_at = now() - INTERVAL '3 years' WHERE id = ?")
                .param(normal)
                .update();

        trash.deleteOldBookmarks();

        assertThat(exists(old)).isFalse();
        assertThat(exists(almostOld)).isTrue();
        assertThat(exists(normal)).isTrue();
    }

    @Test
    void keepsABookmarkThatTheOwnerTakesOutAtTheLastMoment() {
        UUID bookmark = insert("31 days");

        // The owner was faster, but the change is not complete when the job starts.
        CompletableFuture<Void> job = transaction.execute(_ -> {
            jdbc.sql("UPDATE bookmarks SET deleted_at = NULL WHERE id = ?")
                    .param(bookmark)
                    .update();

            CompletableFuture<Void> started = CompletableFuture.runAsync(trash::deleteOldBookmarks);
            await().until(this::someoneWaits);

            return started;
        });
        job.join();

        assertThat(exists(bookmark)).isTrue();
    }

    @Test
    void countsTheBookmarksOfOneUser() {
        UUID owner = UUID.randomUUID();
        insert(owner, null);
        insert(owner, null);
        insert(owner, "1 day");

        assertThat(statistics.countOf(owner)).isEqualTo(new UserBookmarkNumbers(2, 1));
        assertThat(statistics.countOf(UUID.randomUUID())).isEqualTo(new UserBookmarkNumbers(0, 0));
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

    /** @param timeInTheTrash {@code null} for a bookmark that is not in the trash */
    private UUID insert(UUID owner, String timeInTheTrash) {
        return jdbc.sql("""
                        INSERT INTO bookmarks (account_id, url, deleted_at)
                        VALUES (:owner, 'https://a.example/' || uuidv4(), now() - CAST(:time AS INTERVAL)) RETURNING id
                        """)
                .param("owner", owner)
                .param("time", timeInTheTrash)
                .query(UUID.class)
                .single();
    }

    private boolean exists(UUID bookmark) {
        return jdbc.sql("SELECT count(*) FROM bookmarks WHERE id = ?")
                        .param(bookmark)
                        .query(Long.class)
                        .single()
                == 1;
    }
}
