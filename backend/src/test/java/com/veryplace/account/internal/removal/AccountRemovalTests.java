package com.veryplace.account.internal.removal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountDataRemover;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.internal.photo.PhotoCleanup;
import com.veryplace.export.FullAccount;
import com.veryplace.files.internal.service.FileCleanup;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    FullAccount.class,
    AccountRemovalTests.BreakableRemover.class
})
@SpringBootTest
@AutoConfigureMockMvc
class AccountRemovalTests {

    /**
     * Tables that a full account does not need, because their rows live only for a short time. When this test names your
     * new table, fill it in {@link FullAccount} and write an {@link AccountDataRemover} for it.
     */
    private static final String[] EMPTY_BEFORE = {
        "account_restores",
        "admin_actions",
        "deleted_uploads",
        "email_changes",
        "email_undos",
        "email_verifications",
        "notifications",
        "password_resets"
    };

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    FullAccount account;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    AccountRemovalService removals;

    @Autowired
    FileCleanup files;

    @Autowired
    PhotoCleanup photos;

    @Autowired
    SharingService sharing;

    @Autowired
    BreakableRemover breakable;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        storage.reset();
        breakable.isBroken = false;
        asha = users.createAndLogIn();
    }

    @Test
    void removesEverythingAfterThirtyDays() throws Exception {
        account.fill(asha, "goa");
        account.uploadFile(asha, "tickets.pdf");
        assertThat(rowsOf(asha)).as("a table that no test fills").doesNotContainValue(0L);

        change("deleted_at = now() - interval '30 days 1 minute'");
        removals.removeOld();

        // The files wait for the next job, and their traffic has only an ID and a number.
        assertThat(rowsOf(asha)).allSatisfy((table, rows) -> {
            if (!table.equals("files") && !table.equals("file_traffic")) {
                assertThat(rows).as(table).isZero();
            }
        });
        assertThat(count("SELECT count(*) FROM accounts WHERE id = ?", asha.id()))
                .isZero();

        files.deleteOldFiles();
        assertThat(rowsOf(asha)).containsEntry("files", 0L);

        jdbc.sql("UPDATE account_photos SET created_at = now() - interval '2 hours'")
                .update();
        photos.deleteUnused();
        assertThat(storage.size())
                .as("only the screenshot waits for its own job")
                .isEqualTo(1);
    }

    @Test
    void keepsTheDataOfOthers() throws Exception {
        TestUser ravi = users.createAndLogIn();
        account.fill(ravi, "delhi");
        account.fill(asha, "goa");
        Map<String, Long> before = rowsOf(ravi);

        change("deleted_at = now() - interval '31 days'");
        removals.removeOld();
        files.deleteOldFiles();

        assertThat(rowsOf(ravi)).isEqualTo(before);
        mvc.perform(get("/api/v1/accounts/me").with(ravi)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "deleted_at = NULL",
                "deleted_at = now() - interval '29 days 23 hours'",
                // Confirmed long ago
                "created_at = now() - interval '900 days', updated_at = now() - interval '900 days'",
                "email_verified_at = NULL, updated_at = now() - interval '6 days 23 hours'"
            })
    void keepsAnAccountThatIsNotDue(String values) {
        change(values);

        removals.removeOld();

        assertThat(count("SELECT count(*) FROM accounts WHERE id = ?", asha.id()))
                .isOne();
    }

    @Test
    void removesASignUpThatNobodyConfirmed() {
        change("email_verified_at = NULL, updated_at = now() - interval '7 days 1 minute'");

        removals.removeOld();

        assertThat(count("SELECT count(*) FROM accounts WHERE id = ?", asha.id()))
                .isZero();
    }

    /** Somebody who asked for a new link yesterday still wants the account. */
    @Test
    void waitsAgainAfterANewLinkToConfirm() {
        change("email_verified_at = NULL, updated_at = now() - interval '20 days'");
        jdbc.sql("""
                INSERT INTO email_verifications (account_id, token_hash, created_at, expires_at)
                VALUES (?, sha256(gen_random_uuid()::text::bytea), now() - interval '1 day', now())
                """).param(asha.id()).update();

        removals.removeOld();

        assertThat(count("SELECT count(*) FROM accounts WHERE id = ?", asha.id()))
                .isOne();
    }

    @Test
    void anotherUserCanTakeTheUsernameButNeverGetsTheOldLinks() throws Exception {
        String username = usernameOf(asha, "goa");
        send(post("/api/v1/links"), asha, "{\"targetUrl\": \"https://a.example\", \"name\": \"trip\"}")
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/shared-items/" + username + "/trip")).andExpect(status().isOk());

        change("deleted_at = now() - interval '30 days 1 minute'");
        removals.removeOld();

        TestUser ravi = users.createAndLogIn();
        mvc.perform(get("/api/v1/username-availability")
                        .param("username", username)
                        .with(ravi))
                .andExpect(jsonPath("$.available").value(true));
        mvc.perform(get("/api/v1/shared-items/" + username + "/trip")).andExpect(status().isNotFound());
    }

    /** A problem in one module must not leave a half of the account. */
    @Test
    void removesNothingWhenOnePartFails() throws Exception {
        account.fill(asha, "goa");
        change("deleted_at = now() - interval '30 days 1 minute'");
        Map<String, Long> before = rowsOf(asha);
        breakable.isBroken = true;

        removals.removeOld();

        assertThat(rowsOf(asha)).isEqualTo(before);
    }

    /** The content is the same in both tests: once the file is still here, and once only its checksum. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void nobodyCanShareABlockedFileAgain(boolean isFileStillHere) throws Exception {
        String content = "Harmful " + UUID.randomUUID();
        String file = account.uploadFile(asha, "a.txt", content);
        send(post("/api/v1/files/{fileId}/share", file), asha, "{}").andExpect(status().isCreated());
        sharing.block(
                jdbc.sql("SELECT shared_item_id FROM files WHERE id = ?")
                        .param(UUID.fromString(file))
                        .query(UUID.class)
                        .single(),
                BlockReason.HARMFUL);

        if (!isFileStillHere) {
            jdbc.sql("UPDATE files SET deleted_at = to_timestamp(0) WHERE id = ?")
                    .param(UUID.fromString(file))
                    .update();
            files.deleteOldFiles();
        }

        change("deleted_at = now() - interval '30 days 1 minute'");
        removals.removeOld();
        files.deleteOldFiles();
        assertThat(count("SELECT count(*) FROM shared_items WHERE account_id = ?", asha.id()))
                .isZero();

        TestUser ravi = users.createAndLogIn();
        String sameContent = account.uploadFile(ravi, "b.txt", content);
        send(post("/api/v1/files/{fileId}/share", sameContent), ravi, "{}")
                .andExpect(jsonPath("$.code").value("FILE_BLOCKED"));

        String otherContent = account.uploadFile(ravi, "c.txt", "Fine " + UUID.randomUUID());
        send(post("/api/v1/files/{fileId}/share", otherContent), ravi, "{}").andExpect(status().isCreated());
    }

    /** An upload that is still on its way must not stay behind without an owner. */
    @Test
    void alsoRemovesAFileThatArrivesLater() throws Exception {
        UUID file = UUID.fromString(account.uploadFile(asha, "a.txt"));
        jdbc.sql("UPDATE files SET uploaded_at = NULL WHERE id = ?").param(file).update();

        change("deleted_at = now() - interval '30 days 1 minute'");
        removals.removeOld();
        jdbc.sql("UPDATE files SET uploaded_at = now() WHERE id = ?")
                .param(file)
                .update();
        files.deleteOldFiles();

        assertThat(storage.size()).isZero();
        assertThat(rowsOf(asha)).containsEntry("files", 0L);
    }

    /** How many rows of this user each table has. New tables join by themselves. */
    private Map<String, Long> rowsOf(TestUser user) {
        Map<String, Long> rows = new TreeMap<>();

        jdbc.sql("SELECT table_name FROM information_schema.columns"
                        + " WHERE table_schema = 'public' AND column_name = 'account_id'")
                .query(String.class)
                .list()
                .forEach(table -> rows.put(
                        table, count("SELECT count(*) FROM %s WHERE account_id = ?".formatted(table), user.id())));

        for (String table : EMPTY_BEFORE) {
            assertThat(rows).containsKey(table);

            if (rows.get(table) == 0 && isUsable(user)) {
                rows.remove(table);
            }
        }

        return rows;
    }

    private boolean isUsable(TestUser user) {
        return count("SELECT count(*) FROM accounts WHERE id = ? AND deleted_at IS NULL", user.id()) == 1;
    }

    private long count(String sql, UUID accountId) {
        return jdbc.sql(sql).param(accountId).query(Long.class).single();
    }

    private void change(String values) {
        jdbc.sql("UPDATE accounts SET " + values + " WHERE id = ?")
                .param(asha.id())
                .update();
    }

    private String usernameOf(TestUser user, String start) throws Exception {
        account.chooseUsername(user, start);

        return jdbc.sql("SELECT username FROM usernames WHERE account_id = ?")
                .param(user.id())
                .query(String.class)
                .single();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, TestUser user, String body) throws Exception {

        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Runs last, so the others have deleted their rows already. */
    @TestComponent
    static class BreakableRemover implements AccountDataRemover {

        volatile boolean isBroken;

        @Override
        public void removeAll(UUID accountId) {
            if (isBroken) {
                throw new IllegalStateException("Expected by the test");
            }
        }
    }
}
