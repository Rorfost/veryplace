package com.veryplace.admin.internal.overview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.storage.FileKey;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** Other tests use the same database, so these tests look at how much each number grows. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class OverviewControllerTests {

    private static final int MB = 1024 * 1024;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    TestUser admin;
    DocumentContext before;

    @BeforeEach
    void openArea() throws Exception {
        admin = admins.createAndOpenArea();
        before = readOverview();
    }

    @Test
    void countsEveryAccountInOneGroup() throws Exception {
        insertAccount("1 day", true, false);
        insertAccount("8 days", true, false);
        insertAccount("1 day", false, false);
        insertAccount("1 day", true, true);
        insertAccount("1 day", false, true);
        insertBlockedAccount();

        DocumentContext after = readOverview();

        assertGrown(after, "$.accounts.users", 2);
        assertGrown(after, "$.accounts.newUsers", 1);
        assertGrown(after, "$.accounts.waiting", 1);
        assertGrown(after, "$.accounts.blocked", 1);
        assertGrown(after, "$.accounts.deleted", 2);
        assertGrown(after, "$.accounts.loggedIn", 0);
    }

    @Test
    void countsUsersWhoAreLoggedInAndNotTheirDevices() throws Exception {
        TestUser asha = users.createAndLogIn();
        users.logInAgain(asha, "Another device");
        TestUser ravi = users.createAndLogIn();
        // The row can stay in the table for some time.
        jdbc.sql("UPDATE spring_session SET expiry_time = 1 WHERE principal_name = ?")
                .param(ravi.id().toString())
                .update();

        assertGrown(readOverview(), "$.accounts.loggedIn", 1);
    }

    @Test
    void countsWhatPeopleShareByKind() throws Exception {
        UUID link = insertItem("LINK", "1 day", 5);
        insertItem("LINK", "8 days", 2);
        insertItem("SECRET", "1 day", 0);
        jdbc.sql("UPDATE shared_items SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?")
                .param(link)
                .update();
        insertOpens(link, "6 days", 4);
        insertOpens(link, "8 days", 1);

        DocumentContext after = readOverview();

        assertGrown(after, kind("LINK", "items"), 2);
        assertGrown(after, kind("LINK", "newItems"), 1);
        assertGrown(after, kind("LINK", "blockedItems"), 1);
        assertGrown(after, kind("LINK", "opens"), 7);
        assertGrown(after, kind("SECRET", "items"), 1);
        assertGrown(after, kind("TEXT", "items"), 0);
        assertGrown(after, "$.sharing.newOpens", 4);
        assertGrown(after, "$.sharing.itemsOfGuests", 0);
    }

    @Test
    void countsWhatGuestsShare() throws Exception {
        UUID item = insertItem("TEXT", "1 day", 0);
        jdbc.sql("""
                        UPDATE shared_items
                        SET account_id = NULL, guest_key_hash = sha256('key'), expires_at = now() + interval '1 day'
                        WHERE id = ?
                        """).param(item).update();

        DocumentContext after = readOverview();

        assertGrown(after, "$.sharing.itemsOfGuests", 1);
        assertGrown(after, kind("TEXT", "items"), 1);
    }

    /** Nobody may think that a kind is missing, or that something is wrong with it. */
    @Test
    void showsEveryKindAlsoWithoutItems() {
        assertThat(before.<List<String>>read("$.sharing.kinds[*].kind"))
                .containsExactly("LINK", "TEXT", "SECRET", "FILE", "NOTE", "COLLECTION");
    }

    @Test
    void countsFilesAndTheirSpace() throws Exception {
        insertFile(3 * MB, "uploaded_at = now()");
        insertFile(2 * MB, "uploaded_at = now(), deleted_at = now()");
        // Failed, so it takes no space.
        insertFile(MB, "created_at = now() - interval '1 hour'");
        jdbc.sql("""
                        INSERT INTO file_traffic (day, account_id, used_by, bytes)
                        VALUES (current_date, uuidv4(), 'VISITORS', 7), (current_date - 31, uuidv4(), 'VISITORS', 100)
                        """).update();

        DocumentContext after = readOverview();

        assertGrown(after, "$.files.files", 1);
        assertGrown(after, "$.files.filesInTheTrash", 1);
        assertGrown(after, "$.files.bytesInTheTrash", 2 * MB);
        assertGrown(after, "$.files.storage.usedBytes", 5 * MB);
        assertGrown(after, "$.files.traffic.usedBytes", 7);
        assertThat(numberIn(after, "$.files.storage.maxBytes")).isEqualTo(1024L * 1024 * MB);
        assertThat(numberIn(after, "$.files.database.usedBytes")).isPositive();
        assertThat(numberIn(after, "$.files.database.maxBytes")).isEqualTo(950L * MB);
    }

    @Test
    void countsCollectionsWithoutTheTrash() throws Exception {
        insertCollection("Trips", null);
        insertCollection("Old trips", "now");

        assertGrown(readOverview(), "$.collections", 1);
    }

    @Test
    void countsNotesWithoutTheTrash() throws Exception {
        insertNote(null);
        insertNote("now");

        assertGrown(readOverview(), "$.notes", 1);
    }

    @Test
    void countsTasksWithoutTheTrash() throws Exception {
        insertTask(null);
        insertTask("now");

        assertGrown(readOverview(), "$.tasks", 1);
    }

    @Test
    void countsBookmarksWithoutTheTrash() throws Exception {
        insertBookmark(null);
        insertBookmark("now");

        assertGrown(readOverview(), "$.bookmarks", 1);
    }

    @Test
    void countsWhatWaitsForTheAdmin() throws Exception {
        insertCase("NEW");
        insertCase("NEW");
        insertCase("IN_PROGRESS");
        insertCase("RESOLVED");
        insertMessage("NEW");
        insertMessage("IN_PROGRESS");
        insertMessage("IN_PROGRESS");
        insertMessage("RESOLVED");

        DocumentContext after = readOverview();

        assertGrown(after, "$.feedback.newCases", 2);
        assertGrown(after, "$.feedback.casesInProgress", 1);
        assertGrown(after, "$.feedback.newMessages", 1);
        assertGrown(after, "$.feedback.messagesInProgress", 2);
    }

    @Test
    void countsJobsWithProblems() throws Exception {
        saveRun("delete-old-files", false);
        before = readOverview();

        saveRun("delete-old-files", true);

        assertGrown(readOverview(), "$.jobsWithProblems", 1);
    }

    @Test
    void showsWhereTheLogsAre() {
        assertThat(before.<String>read("$.logsAddress")).isEqualTo("https://logs.example.com");
    }

    private DocumentContext readOverview() throws Exception {
        return JsonPath.parse(mvc.perform(get("/api/v1/admin/overview").with(admin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    private void assertGrown(DocumentContext after, String path, long expected) {
        assertThat(numberIn(after, path) - numberIn(before, path)).as(path).isEqualTo(expected);
    }

    private static long numberIn(DocumentContext overview, String path) {
        Object found = overview.read(path);

        // A search with a condition gives a list.
        return ((Number) (found instanceof List<?> list ? list.getFirst() : found)).longValue();
    }

    private static String kind(String kind, String field) {
        return "$.sharing.kinds[?(@.kind == '%s')].%s".formatted(kind, field);
    }

    private void insertAccount(String age, boolean isConfirmed, boolean isDeleted) {
        jdbc.sql("""
                        INSERT INTO accounts (email, name, created_at, email_verified_at, deleted_at)
                        VALUES (?, 'Test user', now() - ?::interval, CASE WHEN ? THEN now() END, CASE WHEN ? THEN now() END)
                        """)
                .params(UUID.randomUUID() + "@example.com", age, isConfirmed, isDeleted)
                .update();
    }

    private void insertBlockedAccount() {
        jdbc.sql("""
                        INSERT INTO accounts (email, name, email_verified_at, blocked_at, block_reason)
                        VALUES (?, 'Test user', now(), now(), 'SPAM')
                        """).param(UUID.randomUUID() + "@example.com").update();
    }

    private UUID insertItem(String kind, String age, int opens) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code, created_at, open_count)
                        VALUES (uuidv4(), ?, left(translate(md5(random()::text), '01ae', 'ghjk'), 22), now() - ?::interval, ?)
                        RETURNING id
                        """).params(kind, age, opens).query(UUID.class).single();
    }

    private void insertOpens(UUID itemId, String age, int opens) {
        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (?, now() - ?::interval, '', 'PHONE', ?)
                        """).params(itemId, age, opens).update();
    }

    private void saveRun(String job, boolean failed) {
        jdbc.sql("""
                        INSERT INTO job_runs (job, started_at, ended_at, failed) VALUES (:job, now(), now(), :failed)
                        ON CONFLICT (job) DO UPDATE SET started_at = now(), ended_at = now(), failed = :failed
                        """).param("job", job).param("failed", failed).update();
    }

    private void insertCase(String status) {
        jdbc.sql("""
                        INSERT INTO report_cases (id, shared_item_id, item_kind, link, status, last_report_at)
                        VALUES (uuidv7(), uuidv4(), 'LINK', '/s/abc', ?, now())
                        """).param(status).update();
    }

    private void insertMessage(String status) {
        jdbc.sql("""
                        INSERT INTO feedback (id, account_id, kind, message, status, created_at)
                        VALUES (uuidv7(), uuidv4(), 'IDEA', 'Hello', ?, now())
                        """).param(status).update();
    }

    /** @param deletedAt {@code null} for a collection that is not in the trash */
    private void insertCollection(String name, String deletedAt) {
        jdbc.sql("""
                        INSERT INTO collections (account_id, name, deleted_at)
                        VALUES (uuidv4(), ?, CAST(? AS TIMESTAMPTZ))
                        """).params(name, deletedAt).update();
    }

    /** @param deletedAt {@code null} for a note that is not in the trash */
    private void insertNote(String deletedAt) {
        jdbc.sql("""
                        INSERT INTO notes (account_id, content, text, deleted_at)
                        VALUES (uuidv4(), '{}', '', CAST(? AS TIMESTAMPTZ))
                        """).param(deletedAt).update();
    }

    /** @param deletedAt {@code null} for a task that is not in the trash */
    private void insertTask(String deletedAt) {
        jdbc.sql("""
                        INSERT INTO tasks (account_id, title, deleted_at)
                        VALUES (uuidv4(), 'A task', CAST(? AS TIMESTAMPTZ))
                        """).param(deletedAt).update();
    }

    /** @param deletedAt {@code null} for a bookmark that is not in the trash */
    private void insertBookmark(String deletedAt) {
        jdbc.sql("""
                        INSERT INTO bookmarks (account_id, url, deleted_at)
                        VALUES (uuidv4(), 'https://a.example', CAST(? AS TIMESTAMPTZ))
                        """).param(deletedAt).update();
    }

    private void insertFile(int size, String state) {
        UUID id = jdbc.sql("""
                        INSERT INTO files (account_id, storage_key, name, content_type, size_bytes, sha256)
                        VALUES (uuidv4(), ?, 'a.txt', 'text/plain', ?, sha256('a')) RETURNING id
                        """)
                .params(FileKey.create().value(), size)
                .query(UUID.class)
                .single();

        jdbc.sql("UPDATE files SET " + state + " WHERE id = ?").param(id).update();
    }
}
