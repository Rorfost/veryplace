package com.veryplace.collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** Moves made-up folders with all difficult cases. It has its own schema, so it can start before the move. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestCollections.class})
@SpringBootTest
@AutoConfigureMockMvc
class FoldersToCollectionsTests {

    private static final String SCHEMA = "before_the_move";
    private static final UUID ASHA = UUID.randomUUID();
    private static final UUID RAVI = UUID.randomUUID();

    @Autowired
    DataSource database;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @BeforeEach
    void goBackToTheTimeOfTheFolders() {
        jdbc.sql("DROP SCHEMA IF EXISTS %s CASCADE".formatted(SCHEMA)).update();
        flyway("61").migrate();
    }

    @AfterEach
    void cleanUp() {
        jdbc.sql("DROP SCHEMA IF EXISTS %s CASCADE".formatted(SCHEMA)).update();
    }

    @Test
    void everyFolderBecomesACollectionWithTheSameThings() {
        UUID trips = folder("note", ASHA, "Trips");
        UUID empty = folder("note", ASHA, "Empty");
        UUID news = folder("bookmark", ASHA, "News");
        UUID old = note(ASHA, trips, "Old", 5, false);
        UUID recent = note(ASHA, trips, "New", 1, false);
        UUID pinned = note(ASHA, trips, "Pinned", 9, true);
        UUID trashed = note(ASHA, trips, "Trashed", 3, false);
        sql("UPDATE notes SET deleted_at = now() WHERE id = ?", trashed);
        UUID site = bookmark(ASHA, news, "https://a.example");
        note(ASHA, null, "Without a folder", 1, false);

        move();

        // The order is the one of the old list.
        assertThat(thingsIn(trips)).containsExactly(pinned, recent, trashed, old);
        assertThat(thingsIn(news)).containsExactly(site);
        assertThat(thingsIn(empty)).isEmpty();
        assertThat(names(ASHA)).containsExactlyInAnyOrder("Trips", "Empty", "News");
        assertThat(count("collection_things")).isEqualTo(5);
    }

    @Test
    void foldersWithTheSameNameBecomeOne() {
        UUID notes = folder("note", ASHA, "Recipes");
        UUID bookmarks = folder("bookmark", ASHA, "RECIPES");
        UUID ofRavi = folder("bookmark", RAVI, "Recipes");
        UUID soup = note(ASHA, notes, "Soup", 1, false);
        UUID site = bookmark(ASHA, bookmarks, "https://soup.example");
        UUID siteOfRavi = bookmark(RAVI, ofRavi, "https://soup.example");

        move();

        assertThat(names(ASHA)).containsExactly("Recipes");
        assertThat(thingsIn(notes)).containsExactly(soup, site);
        assertThat(thingsIn(ofRavi)).containsExactly(siteOfRavi);
        assertThat(newIdOf(bookmarks)).isEqualTo(notes);
        assertThat(newIdOf(notes)).isEqualTo(notes);
    }

    @Test
    void aFolderJoinsACollectionThatIsThereAlready() {
        UUID mine = insert("INSERT INTO collections (account_id, name) VALUES (?, 'trips') RETURNING id", ASHA);
        UUID task = UUID.randomUUID();
        sql(
                "INSERT INTO collection_things (collection_id, kind, thing_id, position) VALUES (?, 'TASK', ?, 1)",
                mine,
                task);
        insert("INSERT INTO collections (account_id, name, deleted_at) VALUES (?, 'News', now()) RETURNING id", ASHA);
        UUID trips = folder("note", ASHA, "Trips");
        UUID news = folder("note", ASHA, "News");
        UUID note = note(ASHA, trips, "Goa", 1, false);

        move();

        assertThat(thingsIn(mine)).containsExactly(task, note);
        assertThat(newIdOf(trips)).isEqualTo(mine);
        // The one in the trash stays there, and the folder gets its own.
        assertThat(newIdOf(news)).isEqualTo(news);
    }

    @Test
    void nobodyLosesSomethingBecauseOfALimit() {
        for (String kind : List.of("note", "bookmark")) {
            sql(
                    "INSERT INTO %s_folders (account_id, name) SELECT ?, '%s ' || n FROM generate_series(1, 200) n"
                            .formatted(kind, kind),
                    ASHA);
        }

        UUID large = folder("note", RAVI, "Large");
        sql("""
                INSERT INTO notes (account_id, folder_id, content, text)
                SELECT ?, ?, '{}', 'Text' FROM generate_series(1, 700)
                """, RAVI, large);

        move();

        assertThat(names(ASHA)).hasSize(400);
        assertThat(thingsIn(large)).hasSize(700).doesNotHaveDuplicates();
    }

    /** So we can go back to the version before. */
    @Test
    void theOldFoldersStay() {
        UUID trips = folder("note", ASHA, "Trips");
        note(ASHA, trips, "Goa", 1, false);

        move();

        assertThat(count("note_folders")).isOne();
        assertThat(count("notes WHERE folder_id IS NOT NULL")).isOne();
    }

    // Old addresses

    @Test
    void theIdOfAnOldFolderOpensItsCollection() throws Exception {
        TestUser asha = users.createAndLogIn();
        String recipes = collections.create(asha, "Recipes");
        UUID oldFolder = UUID.randomUUID();
        jdbc.sql("INSERT INTO collections_from_folders (folder_id, collection_id) VALUES (?, ?::uuid)")
                .params(oldFolder, recipes)
                .update();

        collections
                .open(asha, oldFolder.toString())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recipes));
        collections.open(users.createAndLogIn(), oldFolder.toString()).andExpect(status().isNotFound());

        mvc.perform(delete("/api/v1/collections/" + recipes).with(asha)).andExpect(status().isNoContent());
        collections.open(asha, oldFolder.toString()).andExpect(status().isNotFound());
    }

    private void move() {
        flyway("62").migrate();
    }

    private Flyway flyway(String version) {
        return Flyway.configure()
                .dataSource(database)
                .schemas(SCHEMA)
                .target(version)
                .load();
    }

    private UUID folder(String kind, UUID accountId, String name) {
        return insert(
                "INSERT INTO %s_folders (account_id, name) VALUES (?, ?) RETURNING id".formatted(kind),
                accountId,
                name);
    }

    private UUID note(UUID accountId, UUID folderId, String title, int daysAgo, boolean pinned) {
        return insert("""
                INSERT INTO notes (account_id, folder_id, title, content, text, changed_at, pinned)
                VALUES (?, ?::uuid, ?, '{}', '', now() - ? * interval '1 day', ?) RETURNING id
                """, accountId, folderId, title, daysAgo, pinned);
    }

    private UUID bookmark(UUID accountId, UUID folderId, String url) {
        return insert(
                "INSERT INTO bookmarks (account_id, folder_id, url) VALUES (?, ?, ?) RETURNING id",
                accountId,
                folderId,
                url);
    }

    private List<UUID> thingsIn(UUID collectionId) {
        return old("SELECT thing_id FROM collection_things WHERE collection_id = ? ORDER BY position", collectionId)
                .query(UUID.class)
                .list();
    }

    private List<String> names(UUID accountId) {
        return old("SELECT name FROM collections WHERE account_id = ?", accountId)
                .query(String.class)
                .list();
    }

    private UUID newIdOf(UUID folderId) {
        return insert("SELECT collection_id FROM collections_from_folders WHERE folder_id = ?", folderId);
    }

    private long count(String rows) {
        return old("SELECT count(*) FROM " + rows).query(Long.class).single();
    }

    private UUID insert(String sql, Object... values) {
        return old(sql, values).query(UUID.class).single();
    }

    private void sql(String sql, Object... values) {
        old(sql, values).update();
    }

    /** Runs in the old schema. */
    private JdbcClient.StatementSpec old(String sql, Object... values) {
        String inSchema = sql.replaceAll(
                "(FROM|INTO|UPDATE) (notes|note_folders|bookmarks|bookmark_folders|collections|collection_things|collections_from_folders)\\b",
                "$1 " + SCHEMA + ".$2");

        return jdbc.sql(inSchema).params(values);
    }
}
