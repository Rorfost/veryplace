package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import com.veryplace.collections.TestCollections;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.files.internal.service.UsageWarnings;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The limits for space and traffic. Here they are small: 100 MB for everybody, 60 MB for one user, 1000 MB traffic. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest(
        properties = {
            "veryplace.usage.max-files=100MB",
            "veryplace.usage.max-files-per-user=60MB",
            "veryplace.usage.max-traffic=1000MB",
            "veryplace.usage.max-database=1TB",
            "veryplace.team.email=team@example.com"
        })
@AutoConfigureMockMvc
class FileUsageTests {

    private static final int MB = 1024 * 1024;
    private static final UUID SOMEBODY = UUID.randomUUID();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    UsageWarnings warnings;

    @MockitoBean
    EmailSender emails;

    TestUser asha;

    @BeforeEach
    void startEmpty() throws Exception {
        for (String table : List.of("files", "file_traffic", "rate_limits")) {
            jdbc.sql("DELETE FROM " + table).update();
        }

        storage.reset();
        asha = users.createAndLogIn();
    }

    // Space

    @Test
    void showsHowMuchSpaceMyFilesUse() throws Exception {
        insertFile(asha.id(), 10 * MB, "1 day", true);
        moveToTrash(insertFile(asha.id(), 5 * MB, "1 day", true));
        insertFile(asha.id(), MB, "1 minute", false);
        // Failed, so it takes no space.
        insertFile(asha.id(), 7 * MB, "11 minutes", false);
        insertFile(SOMEBODY, 20 * MB, "1 day", true);

        mvc.perform(get("/api/v1/file-storage").with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.usedBytes").value(16 * MB))
                .andExpect(jsonPath("$.trashBytes").value(5 * MB))
                .andExpect(jsonPath("$.maxBytes").value(60 * MB));
    }

    /** Mia has 60 MB. The storage of 100 MB has the content only once. */
    @Test
    void savesTheFilesThatFitAndNamesTheOthers() throws Exception {
        TestUser mia = users.createAndLogIn();
        TestUser leo = users.createAndLogIn();
        UUID collectionId = TestCollections.insert(jdbc, asha.id());
        for (int size : List.of(20, 19, 18, 10)) {
            jdbc.sql("INSERT INTO collection_things (collection_id, kind, thing_id, position) VALUES (?, 'FILE', ?, ?)")
                    .params(collectionId, insertFile(asha.id(), size * MB, "1 day", true), 100 - size)
                    .update();
        }
        jdbc.sql("""
                        INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                        VALUES ('COLLECTION', ?, ?, ?, 'VIEW')
                        """).params(collectionId, asha.id(), mia.id()).update();

        mvc.perform(post("/api/v1/saved-copies")
                        .with(mia)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kind\": \"COLLECTION\", \"id\": \"%s\"}".formatted(collectionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leftOut.length()").value(1))
                .andExpect(jsonPath("$.leftOut[0].reason").value("NO_SPACE"));

        mvc.perform(get("/api/v1/file-storage").with(mia))
                .andExpect(jsonPath("$.usedBytes").value(57 * MB));

        // All files of Asha are 67 MB, and the ones of Mia need no more space.
        fillFor(leo, 20 * MB);
        fillFor(leo, 13 * MB - 5);
        upload(leo, "hello").andExpect(status().isCreated());
        upload(leo, "!").andExpect(jsonPath("$.code").value("STORAGE_FULL"));
    }

    /** So one person cannot fill the space of somebody else. The owner has 60 MB here. */
    @Test
    void somebodyElseCanUseAQuarterOfMySpace() throws Exception {
        TestUser mia = users.createAndLogIn();
        UUID collectionId = TestCollections.insert(jdbc, asha.id());
        jdbc.sql("""
                        INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                        VALUES ('COLLECTION', ?, ?, ?, 'EDIT')
                        """).params(collectionId, asha.id(), mia.id()).update();
        fillFor(mia, 15 * MB - 5);

        uploadInto(collectionId, mia, "hello").andExpect(status().isCreated());
        uploadInto(collectionId, mia, "!")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OWNER_STORAGE_FULL"));

        // The rest is still free for the owner, and for the own files of the other person.
        uploadInto(collectionId, asha, "!").andExpect(status().isCreated());
        upload(mia, "!").andExpect(status().isCreated());
    }

    /** Files of the owner that this person added, up to this size. */
    private void fillFor(TestUser person, int size) {
        UUID fileId = insertFile(asha.id(), size, "2 days", true);

        jdbc.sql("UPDATE files SET added_by = ? WHERE id = ?")
                .params(person.id(), fileId)
                .update();
    }

    private ResultActions uploadInto(UUID collectionId, TestUser user, String text) throws Exception {
        var file = new MockMultipartFile("file", "a.txt", "text/plain", text.getBytes());

        return mvc.perform(multipart("/api/v1/files")
                .file(file)
                .param("collectionId", collectionId.toString())
                .with(user));
    }

    @Test
    void saysWhenFilesAreOff() throws Exception {
        storage.switchOff();

        mvc.perform(get("/api/v1/file-storage").with(asha))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.usedBytes").value(0));
    }

    @Test
    void refusesNewFilesWhenTheWholeAppIsFull() throws Exception {
        fill(SOMEBODY, 100 * MB - 5);

        upload("hello").andExpect(status().isCreated());
        upload("!")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STORAGE_FULL"));

        assertThat(count("SELECT count(*) FROM files WHERE account_id = ?", asha.id()))
                .isEqualTo(1);
    }

    /** Every module that uses the storage counts, not only the files. */
    @Test
    void profilePhotosUseTheSameSpace() throws Exception {
        fill(SOMEBODY, 100 * MB - 5);
        jdbc.sql("INSERT INTO account_photos (id, storage_key, size_bytes) VALUES (uuidv4(), ?, 1000)")
                .param(FileKey.create().value())
                .update();

        upload("!").andExpect(jsonPath("$.code").value("STORAGE_FULL"));

        jdbc.sql("DELETE FROM account_photos").update();
        upload("!").andExpect(status().isCreated());
    }

    @Test
    void filesInTheTrashStillUseSpace() throws Exception {
        fill(SOMEBODY, 100 * MB);
        jdbc.sql("UPDATE files SET deleted_at = now()").update();

        upload("hello").andExpect(jsonPath("$.code").value("STORAGE_FULL"));

        jdbc.sql("DELETE FROM files").update();
        upload("hello").andExpect(status().isCreated());
    }

    /** Our own space is only free after the content has left the storage. */
    @Test
    void aFileThatIsDeletedForeverFreesTheSpaceOfItsOwnerAtOnce() throws Exception {
        fill(SOMEBODY, 35 * MB);
        fill(asha.id(), 55 * MB);
        moveToTrash(insertFile(asha.id(), 10 * MB, "2 days", true));
        upload("hello").andExpect(jsonPath("$.code").value("YOUR_STORAGE_FULL"));

        mvc.perform(delete("/api/v1/trash").with(asha)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/file-storage").with(asha))
                .andExpect(jsonPath("$.usedBytes").value(55 * MB))
                .andExpect(jsonPath("$.trashBytes").value(0));
        upload("hello").andExpect(jsonPath("$.code").value("STORAGE_FULL"));
    }

    /** Otherwise some minutes without the storage service would fill the whole app with nothing. */
    @Test
    void uploadsThatFailedUseNoSpace() throws Exception {
        for (int i = 0; i < 6; i++) {
            insertFile(SOMEBODY, 20 * MB, "11 minutes", false);
        }

        upload("hello").andExpect(status().isCreated());
    }

    @Test
    void differentUsersAtTheSameMomentCannotPassTheLimitTogether() throws Exception {
        // Now 5 bytes are left, and every upload has 5.
        fill(SOMEBODY, 100 * MB - 5);
        List<TestUser> all = List.of(asha, users.createAndLogIn(), users.createAndLogIn(), users.createAndLogIn());

        List<Integer> answers =
                all.stream()
                        .map(user -> CompletableFuture.supplyAsync(() -> statusOfAnUploadBy(user)))
                        .toList()
                        .stream()
                        .map(CompletableFuture::join)
                        .sorted()
                        .toList();

        assertThat(answers).containsExactly(201, 409, 409, 409);
    }

    @Test
    void oneUserCanHaveALimitToo() throws Exception {
        fill(asha.id(), 60 * MB);

        upload("hello")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("YOUR_STORAGE_FULL"));

        asha = users.createAndLogIn();
        upload("hello").andExpect(status().isCreated());
    }

    // Traffic

    @Test
    void countsEveryUploadAndDownload() throws Exception {
        String id = idOf(upload("hello"));
        assertThat(traffic("OWNER")).isEqualTo(5);

        downloadMyFile(id).andExpect(status().isOk());
        assertThat(traffic("OWNER")).isEqualTo(10);

        String url = share(id);
        look(url);
        assertThat(traffic("VISITORS")).isZero();

        String address = open(url);
        mvc.perform(get(address)).andExpect(status().isOk());
        mvc.perform(get(address)).andExpect(status().isOk());
        assertThat(traffic("VISITORS")).isEqualTo(10);
        assertThat(traffic("OWNER")).isEqualTo(10);
    }

    @Test
    void aDownloadThatNeverStartsUsesNoTraffic() throws Exception {
        String id = idOf(upload("hello"));
        String address = open(share(id));
        storage.breakDown();

        downloadMyFile(id).andExpect(status().isInternalServerError());
        mvc.perform(get(address)).andExpect(status().isInternalServerError());

        assertThat(traffic("OWNER")).isEqualTo(5);
        assertThat(traffic("VISITORS")).isZero();
    }

    /** Visitors stop after 300 MB for the files of one user. This owner and all other users go on. */
    @Test
    void onePopularFileCannotUseUpEverything() throws Exception {
        String id = idOf(upload("hello"));
        String url = share(id);
        String address = open(url);
        insertTraffic(asha.id(), "VISITORS", 0, 300L * MB - 4);
        // Do not look at the limit for everybody here.
        jdbc.sql("UPDATE file_traffic SET day = day - 30 WHERE used_by = 'OWNER'")
                .update();

        assertStopped(mvc.perform(get(address)));
        assertStopped(openRequest(url));
        // Only the open from before counts, and the visitor still sees what the link is.
        look(url).andExpect(status().isOk());
        assertThat(count("SELECT open_count FROM shared_items WHERE account_id = ?", asha.id()))
                .isEqualTo(1);
        downloadMyFile(id).andExpect(status().isOk());
    }

    /** With a limit of 1000 MB, visitors stop at 900 MB. */
    @ParameterizedTest
    @CsvSource({"0, 429", "29, 429", "30, 200"})
    void visitorsStopBeforeTheTrafficOfTheMonthIsUsedUp(int daysAgo, int expected) throws Exception {
        String id = idOf(upload("hello"));
        String url = share(id);
        insertTraffic(SOMEBODY, "OWNER", daysAgo, 900L * MB);

        openRequest(url).andExpect(status().is(expected));
        downloadMyFile(id).andExpect(status().isOk());
    }

    @Test
    void ownersHaveALimitForOneDay() throws Exception {
        String id = idOf(upload("hello"));
        insertTraffic(asha.id(), "OWNER", 1, 500L * MB);
        downloadMyFile(id).andExpect(status().isOk());

        insertTraffic(asha.id(), "OWNER", 0, 500L * MB - 14);
        assertStopped(downloadMyFile(id));
    }

    // Warnings for the team

    @Test
    void saysNothingWhileThereIsEnoughLeft() {
        fill(SOMEBODY, 79 * MB);
        insertTraffic(SOMEBODY, "OWNER", 0, 799L * MB);

        warnings.check();

        verify(emails, never()).send(any());
    }

    @Test
    void warnsTheTeamOnceADayForEachLevel() {
        fill(SOMEBODY, 82 * MB);

        warnings.check();
        warnings.check();

        EmailMessage first = sentEmails(1).getFirst();
        assertThat(first.to()).isEqualTo("team@example.com");
        assertThat(first.subject()).isEqualTo("82% of the space for files is used");
        assertThat(first.paragraphs().getFirst()).startsWith("82 MB of 100 MB.");

        fill(SOMEBODY, 14 * MB);
        warnings.check();
        warnings.check();

        assertThat(sentEmails(2).getLast().subject()).isEqualTo("96% of the space for files is used");
    }

    @Test
    void aWarningThatCouldNotGoOutIsNotLost() {
        fill(SOMEBODY, 96 * MB);
        doThrow(new EmailException("Expected by the test"))
                .doNothing()
                .when(emails)
                .send(any());

        assertThatThrownBy(warnings::check).isInstanceOf(EmailException.class);
        warnings.check();
        warnings.check();

        assertThat(sentEmails(2).getLast().subject()).isEqualTo("96% of the space for files is used");
    }

    @Test
    void warnsAboutTheTrafficAndForgetsOldDays() {
        insertTraffic(SOMEBODY, "OWNER", 29, 500L * MB);
        insertTraffic(SOMEBODY, "VISITORS", 0, 350L * MB);
        insertTraffic(SOMEBODY, "OWNER", 30, 500L * MB);

        warnings.check();

        assertThat(sentEmails(1).getFirst().subject()).isEqualTo("85% of the traffic for files in 30 days is used");
        assertThat(jdbc.sql("SELECT count(*) FROM file_traffic")
                        .query(Integer.class)
                        .single())
                .isEqualTo(2);
    }

    private ResultActions upload(String text) throws Exception {
        return upload(asha, text);
    }

    private ResultActions upload(TestUser user, String text) throws Exception {
        var file = new MockMultipartFile("file", "a.txt", "text/plain", text.getBytes());

        return mvc.perform(multipart("/api/v1/files").file(file).with(user));
    }

    private int statusOfAnUploadBy(TestUser user) {
        try {
            return upload(user, "hello").andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ResultActions downloadMyFile(String id) throws Exception {
        return mvc.perform(get("/api/v1/files/" + id + "/content").with(asha));
    }

    /** Returns the address for visitors in our API. */
    private String share(String id) throws Exception {
        var answer = mvc.perform(post("/api/v1/files/" + id + "/share")
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
        String url = JsonPath.read(textOf(answer), "$.url");

        return "/api/v1/shared-items/" + url.substring(url.lastIndexOf('/') + 1);
    }

    private ResultActions look(String url) throws Exception {
        return mvc.perform(get(url));
    }

    private ResultActions openRequest(String url) throws Exception {
        return mvc.perform(post(url + "/opens")
                .with(csrf().asHeader())
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private String open(String url) throws Exception {
        return JsonPath.read(textOf(openRequest(url)), "$.file.downloadUrl");
    }

    private static void assertStopped(ResultActions answer) throws Exception {
        answer.andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("DOWNLOAD_LIMIT_REACHED"));
    }

    private static String idOf(ResultActions uploaded) throws Exception {
        return JsonPath.read(textOf(uploaded), "$.id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private List<EmailMessage> sentEmails(int count) {
        var sent = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emails, times(count)).send(sent.capture());

        return sent.getAllValues();
    }

    private long traffic(String usedBy) {
        return jdbc.sql("SELECT COALESCE(SUM(bytes), 0) FROM file_traffic WHERE account_id = ? AND used_by = ?")
                .params(asha.id(), usedBy)
                .query(Long.class)
                .single();
    }

    private void insertTraffic(UUID ownerId, String usedBy, int daysAgo, long bytes) {
        jdbc.sql("""
                        INSERT INTO file_traffic (day, account_id, used_by, bytes)
                        VALUES ((now() AT TIME ZONE 'UTC')::date - ?, ?, ?, ?)
                        ON CONFLICT (day, account_id, used_by) DO UPDATE SET bytes = file_traffic.bytes + EXCLUDED.bytes
                        """).params(daysAgo, ownerId, usedBy, bytes).update();
    }

    /** With files of at most 20 MB, and more than one day old. */
    private void fill(UUID ownerId, int size) {
        IntStream.iterate(size, left -> left > 0, left -> left - 20 * MB)
                .forEach(left -> insertFile(ownerId, Math.min(left, 20 * MB), "25 hours", true));
    }

    private UUID insertFile(UUID ownerId, int size, String age, boolean isReady) {
        return jdbc.sql("""
                        INSERT INTO files
                            (account_id, storage_key, name, content_type, size_bytes, sha256, created_at, uploaded_at)
                        VALUES (?, ?, 'old', 'text/plain', ?, sha256('old'), now() - ?::interval,
                            CASE WHEN ? THEN now() END)
                        RETURNING id
                        """)
                .params(ownerId, FileKey.create().value(), size, age, isReady)
                .query(UUID.class)
                .single();
    }

    private void moveToTrash(UUID fileId) {
        jdbc.sql("UPDATE files SET deleted_at = now() WHERE id = ?")
                .param(fileId)
                .update();
    }

    private int count(String sql, UUID ownerId) {
        return jdbc.sql(sql).param(ownerId).query(Integer.class).single();
    }
}
