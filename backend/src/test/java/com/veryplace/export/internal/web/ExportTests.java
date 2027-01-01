package com.veryplace.export.internal.web;

import static com.veryplace.export.FullAccount.FILE_CONTENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import com.veryplace.export.FullAccount;
import com.veryplace.export.internal.service.ExportNotConfirmedException;
import com.veryplace.export.internal.service.ExportService;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    FullAccount.class,
    ExportTests.BreakablePart.class
})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ExportTests {

    private static final String EXPORT = "/api/v1/accounts/me/export";
    private static final String WITH_PASSWORD = "{\"currentPassword\": \"%s\"}".formatted(TestUsers.PASSWORD);

    @LocalServerPort
    int port;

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
    ExportService exports;

    @Autowired
    BreakablePart breakable;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        storage.reset();
        breakable.isBroken = false;
        asha = users.createAndLogIn();
    }

    @Test
    void hasEverythingOfTheUser() throws Exception {
        account.fill(asha, "goa");

        Map<String, byte[]> files = export(asha);

        assertThat(files)
                .containsOnlyKeys(
                        "README.txt",
                        "account.json",
                        "security-history.json",
                        "photo.jpg",
                        "covers/goa collection.jpg",
                        "public-profile.json",
                        "notes/goa plan.md",
                        "shared-by-me.json",
                        "shared-with-me.json",
                        "blocked-people.json",
                        "collections.json",
                        "waiting-things.json",
                        "sent-things.json",
                        "followed-collections.json",
                        "followed-people.json",
                        "thanked-collections.json",
                        "counted-saves.json",
                        "comments.json",
                        "votes.json",
                        "my-choices.json",
                        "my-work.json",
                        "work-of-others.json",
                        "tasks.json",
                        "bookmarks.html",
                        "links.json",
                        "texts/goa text.txt",
                        "texts.json",
                        "secrets.json",
                        "files/goa tickets.txt",
                        "files.json",
                        "feedback/screenshot.jpg",
                        "feedback.json");

        assertThat(JsonPath.<String>read(text(files, "account.json"), "$.email"))
                .isEqualTo(asha.email());
        assertThat(JsonPath.<String>read(text(files, "account.json"), "$.username"))
                .startsWith("goa");
        assertThat(JsonPath.<List<String>>read(text(files, "security-history.json"), "$[*].kind"))
                .containsExactly("DATA_DOWNLOADED", "LOGGED_IN_WITH_PASSWORD");

        assertThat(text(files, "notes/goa plan.md"))
                .startsWith(
                        "---\ntitle: \"goa plan\"\ncollections: [\"goa collection\"]\ntags: [\"goa tag\"]\nlink: \"http://localhost:3000/s/")
                .containsPattern("\ncreated: 20")
                .endsWith("Z\n---\n\nPack the **tent**\n");
        assertThat(JsonPath.<String>read(text(files, "collections.json"), "$[0].name"))
                .isEqualTo("goa collection");
        assertThat(JsonPath.<List<String>>read(text(files, "collections.json"), "$[0].things[*].name"))
                .containsExactly("goa plan", "goa tickets.txt", "goa hotel");
        assertThat(JsonPath.<Integer>read(text(files, "votes.json"), "$[0].results[0].numbers.YES"))
                .isEqualTo(1);
        assertThat(JsonPath.<String>read(text(files, "my-choices.json"), "$[0].choices.Friday"))
                .isEqualTo("YES");
        assertThat(JsonPath.<String>read(text(files, "my-work.json"), "$[0].name"))
                .isEqualTo("goa plan");
        assertThat(JsonPath.<Map<String, Object>>read(text(files, "tasks.json"), "$[0]"))
                .containsEntry("title", "goa task")
                .containsEntry("description", "Ask Ravi")
                .containsEntry("priority", "HIGH")
                .containsEntry("tags", List.of("goa tag"))
                .containsEntry("due", Map.of("date", "2030-01-05", "time", "09:30:00"))
                .containsEntry("reminder", Map.of("kind", "HOUR_BEFORE"))
                .doesNotContainKey("doneAt");
        assertThat(text(files, "bookmarks.html"))
                .contains("<DT><H3>goa collection</H3>")
                .containsPattern(
                        "<DT><A HREF=\"https://a.example/goa\" ADD_DATE=\"\\d+\" TAGS=\"goa tag\">goa hotel</A>")
                .contains("<DD>Near the &lt;beach&gt;");

        assertThat(JsonPath.<String>read(text(files, "links.json"), "$[0].targetUrl"))
                .isEqualTo("https://b.example/goa");
        assertThat(text(files, "texts/goa text.txt")).isEqualTo("First\nSecond");
        assertThat(JsonPath.<String>read(text(files, "texts.json"), "$[0].path"))
                .isEqualTo("texts/goa text.txt");
        assertThat(JsonPath.<String>read(text(files, "secrets.json"), "$[0].label"))
                .isEqualTo("goa wifi");
        assertThat(text(files, "files/goa tickets.txt")).isEqualTo(FILE_CONTENT);
        assertThat(JsonPath.<String>read(text(files, "files.json"), "$[0].link.url"))
                .contains("/s/");
        assertThat(JsonPath.<String>read(text(files, "feedback.json"), "$[0].message"))
                .isEqualTo("goa idea");
        assertThat(storage.openStreams()).isZero();
    }

    @Test
    void neverHasSomethingOfAnotherUser() throws Exception {
        account.fill(users.createAndLogIn(), "somebody");

        Map<String, byte[]> files = export(asha);

        assertThat(files)
                .containsOnlyKeys(
                        "README.txt",
                        "account.json",
                        "security-history.json",
                        "shared-by-me.json",
                        "shared-with-me.json",
                        "blocked-people.json",
                        "collections.json",
                        "waiting-things.json",
                        "sent-things.json",
                        "followed-collections.json",
                        "followed-people.json",
                        "thanked-collections.json",
                        "counted-saves.json",
                        "comments.json",
                        "votes.json",
                        "my-choices.json",
                        "my-work.json",
                        "work-of-others.json",
                        "tasks.json",
                        "bookmarks.html",
                        "links.json",
                        "texts.json",
                        "secrets.json",
                        "files.json",
                        "feedback.json");
        assertThat(files.keySet())
                .allSatisfy(path -> assertThat(text(files, path)).doesNotContain("somebody"));
    }

    @Test
    void leavesOutTheTrash() throws Exception {
        String note = account.create(asha, post("/api/v1/notes"), "{\"title\": \"Old plan\"}");
        String file = account.uploadFile(asha, "old.txt");
        mvc.perform(delete("/api/v1/notes/" + note).with(asha)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/files/" + file).with(asha)).andExpect(status().isNoContent());

        assertThat(export(asha).keySet()).noneMatch(path -> path.toLowerCase().contains("old"));
    }

    @Test
    void aNoteWithoutATitleHasItsFirstLineAsName() throws Exception {
        String id = account.create(asha, post("/api/v1/notes"), """
                {"content": {"type": "doc", "content": [
                    {"type": "paragraph", "content": [{"type": "text", "text": "Call the hotel"}]},
                    {"type": "paragraph", "content": [{"type": "text", "text": "Ask for a boat"}]}
                ]}}
                """);
        mvc.perform(patch("/api/v1/notes/" + id)
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pinned\": true}"))
                .andExpect(status().isOk());

        assertThat(text(export(asha), "notes/Call the hotel.md"))
                .startsWith("---\npinned: true\ncreated: 20")
                .endsWith("---\n\nCall the hotel\n\nAsk for a boat\n");
    }

    /** More than one page of each kind, so nothing is missing between two pages. */
    @Test
    void hasEveryItemOnce() throws Exception {
        int count = 230;
        jdbc.sql("""
                INSERT INTO notes (id, account_id, title, content, text)
                SELECT gen_random_uuid(), :id, 'Note ' || n, '{"type": "doc", "content": [{"type": "paragraph"}]}', ''
                FROM generate_series(1, :count) AS n
                """).param("id", asha.id()).param("count", count).update();
        jdbc.sql("INSERT INTO tasks (id, account_id, title, priority, created_at)"
                        + " SELECT uuidv7(), :id, 'Task ' || n, 'NONE', now() FROM generate_series(1, :count) AS n")
                .param("id", asha.id())
                .param("count", count)
                .update();
        jdbc.sql(
                        "INSERT INTO bookmarks (id, account_id, url, created_at)"
                                + " SELECT uuidv7(), :id, 'https://a.example/' || n, now() FROM generate_series(1, :count) AS n")
                .param("id", asha.id())
                .param("count", count)
                .update();

        // A new account can share only a few things on its first day.
        jdbc.sql("UPDATE accounts SET created_at = now() - interval '2 days' WHERE id = ?")
                .param(asha.id())
                .update();

        for (int i = 0; i < 45; i++) {
            account.create(asha, post("/api/v1/links"), "{\"targetUrl\": \"https://b.example/%d\"}".formatted(i));
        }

        Map<String, byte[]> files = export(asha);

        assertThat(files.keySet().stream().filter(path -> path.startsWith("notes/")))
                .hasSize(count);
        assertThat(JsonPath.<List<String>>read(text(files, "tasks.json"), "$[*].title"))
                .hasSize(count)
                .doesNotHaveDuplicates();
        assertThat(text(files, "bookmarks.html").split("<DT><A ")).hasSize(count + 1);
        assertThat(JsonPath.<List<String>>read(text(files, "links.json"), "$[*].targetUrl"))
                .hasSize(45)
                .doesNotHaveDuplicates();
    }

    @Test
    void saysWhichFilesAreMissing() throws Exception {
        account.uploadFile(asha, "tickets.txt");
        storage.breakDown();

        Map<String, byte[]> files = export(asha);

        assertThat(files).doesNotContainKey("files/tickets.txt").containsKey("tasks.json");
        assertThat(text(files, "files-not-included.txt")).startsWith("files/tickets.txt: We could not read it.");
        assertThat(JsonPath.<String>read(text(files, "files.json"), "$[0].name"))
                .isEqualTo("tickets.txt");
    }

    @Test
    void goesOnWhenAFileBreaksInTheMiddle() throws Exception {
        account.uploadFile(asha, "tickets.txt");
        storage.breakEveryDownloadInTheMiddle();

        Map<String, byte[]> files = export(asha);

        assertThat(FILE_CONTENT).startsWith(text(files, "files/tickets.txt"));
        assertThat(text(files, "files-not-included.txt")).startsWith("files/tickets.txt: Only a part of it is here.");
        assertThat(files).containsKey("feedback.json");
        assertThat(storage.openStreams()).isZero();
    }

    @Test
    void worksWithoutAStorage() throws Exception {
        account.uploadFile(asha, "tickets.txt");
        storage.switchOff();

        assertThat(export(asha)).containsKeys("files-not-included.txt", "tasks.json");
    }

    @Test
    void tellsTheBrowserToSaveIt() throws Exception {
        confirm(asha, WITH_PASSWORD).andExpect(status().isOk());

        mvc.perform(get(EXPORT).with(asha))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string(
                                "Content-Disposition",
                                matchesPattern("attachment; filename=\"veryplace-\\d{4}-\\d\\d-\\d\\d\\.zip\"")))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void asksForThePasswordFirst() throws Exception {
        refuse(get(EXPORT), 403, "EXPORT_NOT_CONFIRMED");

        refuse(confirmation("{\"currentPassword\": \"something else\"}"), 400, "WRONG_CURRENT_PASSWORD");
        refuse(confirmation("{\"username\": \"asha\"}"), 400, "WRONG_CURRENT_PASSWORD");
        refuse(confirmation("{}"), 400, "WRONG_CURRENT_PASSWORD");

        refuse(get(EXPORT), 403, "EXPORT_NOT_CONFIRMED");
    }

    @Test
    void asksForTheUsernameWithoutAPassword() throws Exception {
        String username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        account.create(asha, patch("/api/v1/accounts/me/username"), "{\"username\": \"%s\"}".formatted(username));
        jdbc.sql("UPDATE accounts SET password_hash = NULL, google_id = ? WHERE id = ?")
                .params(UUID.randomUUID().toString(), asha.id())
                .update();

        refuse(confirmation("{\"username\": \"somebody\"}"), 400, "WRONG_USERNAME");
        refuse(confirmation(WITH_PASSWORD), 409, "NO_PASSWORD");

        confirm(asha, "{\"username\": \"%s\"}".formatted(username.toUpperCase()))
                .andExpect(status().isOk());
        mvc.perform(get(EXPORT).with(asha)).andExpect(status().isOk());
    }

    /** Somebody at an open laptop must not profit from a confirmation on the phone. */
    @Test
    void countsOnlyForTheDeviceThatConfirmed() throws Exception {
        TestUser phone = users.logInAgain(asha, "A phone");
        confirm(phone, WITH_PASSWORD).andExpect(status().isOk());

        refuse(get(EXPORT), 403, "EXPORT_NOT_CONFIRMED");
        mvc.perform(get(EXPORT).with(phone)).andExpect(status().isOk());
    }

    @Test
    void endsAfterTenMinutes() throws Exception {
        var answer = confirm(asha, WITH_PASSWORD).andReturn().getResponse().getContentAsString();
        Instant until = Instant.parse(JsonPath.read(answer, "$.downloadableUntil"));

        assertThat(until)
                .isBetween(Instant.now().plusSeconds(590), Instant.now().plusSeconds(600));

        String timeOfTheEnd = "export.possibleUntil";
        var login = new MockHttpSession();

        login.setAttribute(timeOfTheEnd, Instant.now().plusSeconds(60).toEpochMilli());
        exports.checkIsPossible(asha.id(), login);

        login.setAttribute(timeOfTheEnd, Instant.now().minusMillis(1).toEpochMilli());
        assertThatThrownBy(() -> exports.checkIsPossible(asha.id(), login))
                .isInstanceOf(ExportNotConfirmedException.class);
    }

    @Test
    void isPossibleFiveTimesInOneDay() throws Exception {
        for (int i = 0; i < 5; i++) {
            confirm(asha, WITH_PASSWORD).andExpect(status().isOk());
        }

        refuse(confirmation(WITH_PASSWORD), 429, "TOO_MANY_REQUESTS");
    }

    /** Otherwise the browser would show a finished download, and nobody could open the file. */
    @Test
    void breaksTheConnectionWhenSomethingFailsInTheMiddle() throws Exception {
        confirm(asha, WITH_PASSWORD).andExpect(status().isOk());
        breakable.isBroken = true;

        try (HttpClient browser = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + EXPORT))
                    .header(
                            "Cookie",
                            asha.session().getName() + "=" + asha.session().getValue())
                    .build();

            assertThatIOException().isThrownBy(() -> browser.send(request, BodyHandlers.ofByteArray()));
        }
    }

    private Map<String, byte[]> export(TestUser user) throws Exception {
        confirm(user, WITH_PASSWORD).andExpect(status().isOk());

        byte[] zip = mvc.perform(get(EXPORT).with(user))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        return unzip(zip);
    }

    private ResultActions confirm(TestUser user, String proof) throws Exception {
        return mvc.perform(confirmation(proof).with(user));
    }

    private static MockHttpServletRequestBuilder confirmation(String proof) {
        return post(EXPORT).contentType(MediaType.APPLICATION_JSON).content(proof);
    }

    private void refuse(MockHttpServletRequestBuilder request, int status, String code) throws Exception {

        mvc.perform(request.with(asha))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(code));
    }

    private static Map<String, byte[]> unzip(byte[] zip) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();

        try (var content = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = content.getNextEntry(); entry != null; entry = content.getNextEntry()) {
                assertThat(files.put(entry.getName(), content.readAllBytes()))
                        .as("the first file with the name %s", entry.getName())
                        .isNull();
            }
        }

        return files;
    }

    private static String text(Map<String, byte[]> files, String path) {
        return new String(files.get(path), StandardCharsets.UTF_8);
    }

    /** Fails when the test wants it, after the first files are on their way. */
    @TestComponent
    static class BreakablePart implements ExportPart {

        volatile boolean isBroken;

        @Override
        public void write(UUID accountId, ExportFiles files) {
            if (isBroken) {
                throw new IllegalStateException("Expected by the test");
            }
        }
    }
}
