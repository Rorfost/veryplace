package com.veryplace.admin.internal.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** {@link com.veryplace.ownership.OwnershipTests} checks that only the admin reaches these addresses. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestAdmin.class
})
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTests {

    private static final String ADDRESS = "/api/v1/admin/users";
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

    /** In every name of this test, so the search does not find users of other tests. */
    String word;

    @BeforeEach
    void openArea() throws Exception {
        admin = admins.createAndOpenArea();
        word = randomWord();
    }

    // The list

    @Test
    void theNewestUserIsFirst() throws Exception {
        UUID first = insertUser("First " + word);
        UUID second = insertUser("Second " + word);

        list("?search=" + word)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].user.id", contains(second.toString(), first.toString())))
                .andExpect(jsonPath("$.items[0].user.name").value("Second " + word))
                .andExpect(jsonPath("$.items[0].user.username", nullValue()))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    @Test
    void eachStatusHasItsOwnUsers() throws Exception {
        UUID active = insertUser(word);
        UUID waiting = insertUser(word);
        UUID deleted = insertUser(word);
        UUID deletedBeforeConfirming = insertUser(word);
        UUID blocked = insertUser(word);
        UUID blockedAndDeleted = insertUser(word);
        change(waiting, "email_verified_at = NULL");
        change(deleted, "deleted_at = now()");
        change(deletedBeforeConfirming, "email_verified_at = NULL, deleted_at = now()");
        change(blocked, "blocked_at = now(), block_reason = 'SPAM'");
        change(blockedAndDeleted, "blocked_at = now(), block_reason = 'SPAM', deleted_at = now()");

        assertFound("?status=ACTIVE&search=" + word, active);
        assertFound("?status=WAITING&search=" + word, waiting);
        assertFound("?status=BLOCKED&search=" + word, blocked);
        assertFound("?status=DELETED&search=" + word, blockedAndDeleted, deletedBeforeConfirming, deleted);
        list("?search=" + word)
                .andExpect(jsonPath(
                        "$.items[*].user.status",
                        contains("DELETED", "BLOCKED", "DELETED", "DELETED", "WAITING", "ACTIVE")));
    }

    @Test
    void findsAUserByEverythingThatIdentifiesThem() throws Exception {
        UUID asha = insertUser("Asha " + word);
        insertUser("Somebody else");
        String old = "old" + word;
        String current = "new" + word;
        insertUsername(asha, old, "now()");
        insertUsername(asha, current, "NULL");

        assertFound("?search=ASHA " + word.toUpperCase(), asha);
        assertFound("?search= " + current + " ", asha);
        assertFound("?search=@" + current, asha);
        assertFound("?search=" + old, asha);
        assertFound("?search=" + emailOf(asha), asha);
        assertFound("?search=" + asha, asha);
        assertFound("?search=" + asha.toString().toUpperCase(), asha);
        list("?search=" + UUID.randomUUID()).andExpect(jsonPath("$.items", empty()));
    }

    /** The user of an old name must not look like its current owner. */
    @Test
    void theListShowsTheCurrentUsername() throws Exception {
        UUID asha = insertUser(word);
        insertUsername(asha, "old" + word, "now()");
        insertUsername(asha, "new" + word, "NULL");

        list("?search=" + word).andExpect(jsonPath("$.items[*].user.username", contains("new" + word)));
    }

    /** In a normal SQL search, "%" means "everything" and "_" means "any letter". */
    @ParameterizedTest
    @ValueSource(strings = {"%25", "_", "'", "\\"})
    void signsOfSqlAreNormalLetters(String sign) throws Exception {
        insertUser(word + "abc");

        list("?search=" + word + sign).andExpect(status().isOk()).andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void aLongListComesInPages() throws Exception {
        jdbc.sql("INSERT INTO accounts (email, name) SELECT uuidv4() || '@example.com', ? FROM generate_series(1, 25)")
                .param(word)
                .update();

        String first = list("?search=" + word)
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String second = list("?search=" + word + "&cursor=" + JsonPath.read(first, "$.nextCursor"))
                .andExpect(jsonPath("$.items", hasSize(5)))
                .andExpect(jsonPath("$.nextCursor", nullValue()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> found = JsonPath.read(first, "$.items[*].user.id");
        found.addAll(JsonPath.read(second, "$.items[*].user.id"));
        assertThat(found).doesNotHaveDuplicates().hasSize(25);
    }

    @Test
    void refusesWrongFilters() throws Exception {
        list("?status=SOMETHING").andExpect(status().isBadRequest());
        list("?cursor=abc").andExpect(status().isBadRequest());
        list("?search=" + "a".repeat(255)).andExpect(status().isBadRequest());
    }

    // The numbers

    @Test
    void theListShowsHowMuchEachUserUses() throws Exception {
        UUID quiet = insertUser(word);
        UUID busy = insertUser(word);
        insertItem(busy, "LINK", "1 day", 3);
        insertItem(busy, "TEXT", "1 day", 4);
        insertFile(busy, MB, "uploaded_at = now()");
        insertFile(busy, 2 * MB, "uploaded_at = now(), deleted_at = now()");

        list("?search=" + word)
                .andExpect(jsonPath("$.items[0].user.id").value(busy.toString()))
                .andExpect(jsonPath("$.items[0].sharedItems").value(2))
                .andExpect(jsonPath("$.items[0].opens").value(7))
                .andExpect(jsonPath("$.items[0].files").value(1))
                .andExpect(jsonPath("$.items[0].usedBytes").value(3 * MB))
                .andExpect(jsonPath("$.items[1].user.id").value(quiet.toString()))
                .andExpect(jsonPath("$.items[1].sharedItems").value(0))
                .andExpect(jsonPath("$.items[1].usedBytes").value(0));
    }

    @Test
    void showsWhoUsesTheMost() throws Exception {
        jdbc.sql("DELETE FROM files").update();
        jdbc.sql("DELETE FROM shared_items").update();
        UUID small = insertUser(word);
        UUID large = insertUser(word);
        insertUser(word);
        insertFile(small, MB, "uploaded_at = now()");
        insertFile(large, 2 * MB, "uploaded_at = now()");
        insertFile(large, 2 * MB, "deleted_at = now(), uploaded_at = now()");
        insertItem(small, "LINK", "1 day", 9);
        insertItem(large, "LINK", "1 day", 1);
        insertItem(insertUser(word), "LINK", "1 day", 0);
        // The account is gone, but its files are still here for a short time.
        insertFile(UUID.randomUUID(), 9 * MB, "uploaded_at = now()");

        topUsers("SPACE")
                .andExpect(jsonPath("$[*].user.id", contains(large.toString(), small.toString())))
                .andExpect(jsonPath("$[0].usedBytes").value(4 * MB));
        topUsers("OPENS")
                .andExpect(jsonPath("$[*].user.id", contains(small.toString(), large.toString())))
                .andExpect(jsonPath("$[0].opens").value(9));
        topUsers("NAME").andExpect(status().isBadRequest());
    }

    @Test
    void showsTheNumbersOfOneUser() throws Exception {
        UUID asha = insertUser(word);
        UUID link = insertItem(asha, "LINK", "1 day", 5);
        UUID linkOfSomebodyElse = insertItem(UUID.randomUUID(), "LINK", "1 day", 50);
        insertItem(asha, "LINK", "8 days", 2);
        jdbc.sql("UPDATE shared_items SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?")
                .param(link)
                .update();
        insertOpens(link, "1 day", 4);
        insertOpens(link, "8 days", 1);
        insertOpens(linkOfSomebodyElse, "1 day", 40);
        insertFile(asha, MB, "uploaded_at = now()");
        insertFile(asha, 2 * MB, "uploaded_at = now(), deleted_at = now()");
        // Failed, so it takes no space.
        insertFile(asha, MB, "created_at = now() - interval '1 hour'");
        jdbc.sql("""
                        INSERT INTO file_traffic (day, account_id, used_by, bytes)
                        VALUES (current_date, :asha, 'VISITORS', 7), (current_date, :asha, 'OWNER', 2),
                            (current_date - 31, :asha, 'OWNER', 100), (current_date, uuidv4(), 'OWNER', 1000)
                        """).param("asha", asha).update();

        show(asha)
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.sharing.kinds[*].kind", contains("LINK", "TEXT", "SECRET", "FILE", "NOTE", "COLLECTION")))
                .andExpect(jsonPath("$.sharing.kinds[0].items").value(2))
                .andExpect(jsonPath("$.sharing.kinds[0].newItems").value(1))
                .andExpect(jsonPath("$.sharing.kinds[0].blockedItems").value(1))
                .andExpect(jsonPath("$.sharing.kinds[0].opens").value(7))
                .andExpect(jsonPath("$.sharing.kinds[1].items").value(0))
                .andExpect(jsonPath("$.sharing.newOpens").value(4))
                .andExpect(jsonPath("$.files.files").value(1))
                .andExpect(jsonPath("$.files.filesInTheTrash").value(1))
                .andExpect(jsonPath("$.files.usedBytes").value(3 * MB))
                .andExpect(jsonPath("$.files.trafficBytes").value(9));
    }

    // One user

    @Test
    void showsTheAccount() throws Exception {
        TestUser asha = users.createAndLogIn();
        insertUsername(asha.id(), "one" + word, "now() - interval '2 days'");
        insertUsername(asha.id(), "two" + word, "now() - interval '1 day'");
        insertUsername(asha.id(), "three" + word, "NULL");

        show(asha.id())
                .andExpect(jsonPath("$.account.user.id").value(asha.id().toString()))
                .andExpect(jsonPath("$.account.user.email").value(asha.email()))
                .andExpect(jsonPath("$.account.user.name").value("Test user"))
                .andExpect(jsonPath("$.account.user.username").value("three" + word))
                .andExpect(jsonPath("$.account.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.account.oldUsernames", contains("two" + word, "one" + word)))
                .andExpect(jsonPath("$.account.hasPassword").value(true))
                .andExpect(jsonPath("$.account.hasGoogleLogin").value(false))
                .andExpect(jsonPath("$.account.lastLoginAt").isNotEmpty())
                .andExpect(jsonPath("$.account.deletedAt", nullValue()))
                .andExpect(jsonPath("$.account.restorableUntil", nullValue()));
    }

    @Test
    void showsAnAccountThatOnlyUsesGoogle() throws Exception {
        UUID asha = insertUser(word);
        change(asha, "password_hash = NULL, google_id = '" + word + "'");

        show(asha)
                .andExpect(jsonPath("$.account.hasPassword").value(false))
                .andExpect(jsonPath("$.account.hasGoogleLogin").value(true))
                .andExpect(jsonPath("$.account.lastLoginAt", nullValue()));
    }

    @Test
    void showsUntilWhenADeletedAccountCanComeBack() throws Exception {
        UUID asha = insertUser(word);
        change(asha, "deleted_at = '2026-01-01T10:00:00Z'");

        show(asha)
                .andExpect(jsonPath("$.account.user.status").value("DELETED"))
                .andExpect(jsonPath("$.account.deletedAt").value("2026-01-01T10:00:00Z"))
                .andExpect(jsonPath("$.account.restorableUntil").value("2026-01-31T10:00:00Z"));
    }

    @Test
    void showsWhereTheUserIsLoggedIn() throws Exception {
        String chrome = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
                + "Chrome/140.0.0.0 Safari/537.36";
        TestUser asha = users.createAndLogIn(chrome);

        show(asha.id())
                .andExpect(jsonPath("$.devices", hasSize(1)))
                .andExpect(jsonPath("$.devices[0].browser").value("Chrome"))
                .andExpect(jsonPath("$.devices[0].system").value("Windows"))
                .andExpect(jsonPath("$.devices[0].lastUsedAt").isNotEmpty());
    }

    @Test
    void showsTheSecurityHistoryOfThisUserOnly() throws Exception {
        TestUser asha = users.createAndLogIn();
        users.createAndLogIn();

        open(asha.id(), "/security-events")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].kind", contains("LOGGED_IN_WITH_PASSWORD")))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    @Test
    void showsWhatPeopleReportedOfThisUser() throws Exception {
        UUID asha = insertUser(word);
        insertCase(asha, "NEW", "/s/new", "1 hour");
        insertCase(asha, "RESOLVED", "/s/resolved", "2 hours");
        insertCase(UUID.randomUUID(), "NEW", "/s/other", "1 hour");

        open(asha, "/report-cases")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].link", contains("/s/new", "/s/resolved")))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    @Test
    void manyReportsComeInPages() throws Exception {
        UUID asha = insertUser(word);
        for (int hour = 1; hour <= 22; hour++) {
            insertCase(asha, "NEW", "/s/" + hour, hour + " hours");
        }

        String first = open(asha, "/report-cases")
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        open(asha, "/report-cases?cursor=" + JsonPath.read(first, "$.nextCursor"))
                .andExpect(jsonPath("$.items[*].link", contains("/s/21", "/s/22")))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    @Test
    void saysWhenTheUserDoesNotExist() throws Exception {
        UUID nobody = UUID.randomUUID();

        show(nobody)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        open(nobody, "/security-events")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    /** What people save and share is private. The admin sees only how much it is. */
    @Test
    void neverShowsWhatIsPrivate() throws Exception {
        TestUser asha = users.createAndLogIn();
        insertUsername(asha.id(), "asha" + word, "NULL");
        String hidden = "private" + word;
        create(asha, "/api/v1/links", """
                {"targetUrl": "https://example.com/%s", "name": "%s", "password": "%s"}
                """.formatted(hidden, hidden, hidden));
        create(asha, "/api/v1/texts", """
                {"title": "%s", "content": "%s"}
                """.formatted(hidden, hidden));
        create(asha, "/api/v1/secrets", """
                {"label": "%s", "encryptedText": "%s"}
                """.formatted(hidden, hidden + "A".repeat(60)));
        var file =
                new MockMultipartFile("file", hidden + ".txt", "text/plain", hidden.getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/v1/files").file(file).with(asha)).andExpect(status().isCreated());
        insertNote(asha.id(), hidden, false);
        insertNote(asha.id(), hidden, true);
        insertTask(asha.id(), hidden, false);
        insertTask(asha.id(), hidden, true);
        insertBookmark(asha.id(), hidden, false);
        insertBookmark(asha.id(), hidden, true);

        String passwordHash = jdbc.sql("SELECT password_hash FROM accounts WHERE id = ?")
                .param(asha.id())
                .query(String.class)
                .single();

        String details = textOf(show(asha.id())
                // The note is not shared, and there is no collection.
                .andExpect(jsonPath("$.sharing.kinds[?(@.kind != 'FILE')].items", contains(1, 1, 1, 0, 0)))
                .andExpect(jsonPath("$.files.files").value(1))
                .andExpect(jsonPath("$.notes.notes").value(1))
                .andExpect(jsonPath("$.notes.notesInTheTrash").value(1))
                .andExpect(jsonPath("$.tasks.tasks").value(1))
                .andExpect(jsonPath("$.tasks.tasksInTheTrash").value(1))
                .andExpect(jsonPath("$.bookmarks.bookmarks").value(1))
                .andExpect(jsonPath("$.bookmarks.bookmarksInTheTrash").value(1)));

        assertThat(details).doesNotContain(hidden, passwordHash, asha.session().getValue());
        assertThat(textOf(list("?search=" + word))).contains("asha" + word).doesNotContain(hidden);
        assertThat(textOf(topUsers("SPACE"))).doesNotContain(hidden);
        assertThat(textOf(open(asha.id(), "/security-events"))).doesNotContain(hidden);
        assertThat(textOf(open(asha.id(), "/report-cases"))).doesNotContain(hidden);
        // The search must not tell it either.
        list("?search=" + hidden).andExpect(jsonPath("$.items", empty()));
    }

    private ResultActions list(String filters) throws Exception {
        return mvc.perform(
                get(URI.create((ADDRESS + filters).replace(" ", "%20").replace("\\", "%5C")))
                        .with(admin));
    }

    private ResultActions topUsers(String by) throws Exception {
        return mvc.perform(get("/api/v1/admin/top-users").param("by", by).with(admin));
    }

    private ResultActions show(UUID userId) throws Exception {
        return open(userId, "");
    }

    private ResultActions open(UUID userId, String part) throws Exception {
        return mvc.perform(get(ADDRESS + "/" + userId + part).with(admin));
    }

    private void assertFound(String filters, UUID... expected) throws Exception {
        List<String> found = JsonPath.read(textOf(list(filters)), "$.items[*].user.id");

        assertThat(found)
                .as(filters)
                .containsExactly(Stream.of(expected).map(UUID::toString).toArray(String[]::new));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private void create(TestUser owner, String address, String body) throws Exception {
        mvc.perform(post(address)
                        .with(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private static String randomWord() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private UUID insertUser(String name) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, email_verified_at)
                        VALUES (uuidv4() || '@example.com', ?, now()) RETURNING id
                        """).param(name).query(UUID.class).single();
    }

    private void change(UUID accountId, String values) {
        jdbc.sql("UPDATE accounts SET " + values + " WHERE id = ?")
                .param(accountId)
                .update();
    }

    private String emailOf(UUID accountId) {
        return jdbc.sql("SELECT email FROM accounts WHERE id = ?")
                .param(accountId)
                .query(String.class)
                .single();
    }

    private void insertUsername(UUID accountId, String username, String replacedAt) {
        jdbc.sql("INSERT INTO usernames (username, account_id, replaced_at) VALUES (?, ?, " + replacedAt + ")")
                .params(username, accountId)
                .update();
    }

    private UUID insertItem(UUID ownerId, String kind, String age, int opens) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code, created_at, open_count)
                        VALUES (?, ?, left(translate(md5(random()::text), '01ae', 'ghjk'), 22), now() - ?::interval, ?)
                        RETURNING id
                        """).params(ownerId, kind, age, opens).query(UUID.class).single();
    }

    private void insertOpens(UUID itemId, String age, int opens) {
        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (?, now() - ?::interval, '', 'PHONE', ?)
                        """).params(itemId, age, opens).update();
    }

    private void insertCase(UUID ownerId, String status, String link, String age) {
        jdbc.sql("""
                        INSERT INTO report_cases (
                            id, shared_item_id, item_owner_id, item_kind, link, status, last_report_at)
                        VALUES (uuidv7(), uuidv4(), ?, 'LINK', ?, ?, now() - ?::interval)
                        """).params(ownerId, link, status, age).update();
    }

    private void insertNote(UUID accountId, String word, boolean inTheTrash) {
        jdbc.sql("""
                        INSERT INTO notes (account_id, title, content, text, deleted_at)
                        VALUES (:owner, :word, jsonb_build_object('type', :word), :word,
                            CASE WHEN :trash THEN now() END)
                        """)
                .param("owner", accountId)
                .param("word", word)
                .param("trash", inTheTrash)
                .update();
    }

    private void insertTask(UUID accountId, String word, boolean inTheTrash) {
        jdbc.sql("""
                        INSERT INTO tasks (account_id, title, description, deleted_at)
                        VALUES (:owner, :word, :word, CASE WHEN :trash THEN now() END)
                        """)
                .param("owner", accountId)
                .param("word", word)
                .param("trash", inTheTrash)
                .update();
    }

    private void insertBookmark(UUID accountId, String word, boolean inTheTrash) {
        jdbc.sql("""
                        INSERT INTO bookmarks (account_id, url, title, description, deleted_at)
                        VALUES (:owner, 'https://a.example/' || :word, :word, :word, CASE WHEN :trash THEN now() END)
                        """)
                .param("owner", accountId)
                .param("word", word)
                .param("trash", inTheTrash)
                .update();
    }

    private void insertFile(UUID ownerId, int size, String state) {
        UUID id = jdbc.sql("""
                        INSERT INTO files (account_id, storage_key, name, content_type, size_bytes, sha256)
                        VALUES (?, ?, 'a.txt', 'text/plain', ?, sha256('a')) RETURNING id
                        """)
                .params(ownerId, FileKey.create().value(), size)
                .query(UUID.class)
                .single();

        jdbc.sql("UPDATE files SET " + state + " WHERE id = ?").param(id).update();
    }
}
