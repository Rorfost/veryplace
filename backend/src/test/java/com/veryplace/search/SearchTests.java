package com.veryplace.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** The same rules for every kind of item. A new kind in {@link SearchKind} needs only its lines at the end. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SearchTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RateLimiter rateLimiter;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    // Every kind

    @ParameterizedTest
    @EnumSource
    void findsAnItemByItsName(SearchKind kind) throws Exception {
        String id = create(kind);

        // The words can have any order, and the beginning of a word is enough.
        String answer = find("tri GOA");
        String first = kind == SearchKind.COLLECTION ? "$.collections[0]" : "$.items[0]";

        assertThat(idsIn(answer)).containsExactly(id);
        assertThat(JsonPath.<String>read(answer, first + ".kind")).isEqualTo(kind.name());
        assertThat(JsonPath.<String>read(answer, first + ".name"))
                .isEqualTo(kind == SearchKind.LINK ? "a.example/goa-trip" : "Trip to Goa");
        assertThat(JsonPath.<String>read(answer, first + ".savedAt")).isNotEmpty();
        assertThat(JsonPath.<String>read(answer, first + ".url"))
                .isEqualTo(kind == SearchKind.BOOKMARK ? "https://a.example/hotel" : null);

        assertThat(idsIn(find("goa delhi"))).isEmpty();
        assertThat(idsIn(find("oa"))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource
    void neverFindsTheItemOfAnotherUser(SearchKind kind) throws Exception {
        create(kind);

        asha = users.createAndLogIn();

        assertThat(idsIn(find("goa"))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource
    void neverFindsADeletedItem(SearchKind kind) throws Exception {
        String id = create(kind);

        mvc.perform(delete(addressOf(kind) + "/" + id).with(asha)).andExpect(status().isNoContent());

        assertThat(idsIn(find("goa"))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(names = {"COLLECTION", "NOTE", "TASK", "BOOKMARK", "FILE"})
    void findsARestoredItemAgain(SearchKind kind) throws Exception {
        String id = create(kind);
        mvc.perform(delete(addressOf(kind) + "/" + id).with(asha)).andExpect(status().isNoContent());

        mvc.perform(post(addressOf(kind) + "/" + id + "/restore").with(asha)).andExpect(status().isOk());

        assertThat(idsIn(find("goa"))).containsExactly(id);
    }

    @ParameterizedTest
    @EnumSource(names = {"NOTE", "TASK", "BOOKMARK", "TEXT"})
    void looksInTheTextAndShowsThePlace(SearchKind kind) throws Exception {
        String id = create(kind);

        String answer = find("lighthouse");

        assertThat(idsIn(answer)).containsExactly(id);
        assertThat(JsonPath.<String>read(answer, "$.items[0].name")).isEqualTo("Trip to Goa");
        assertThat(JsonPath.<String>read(answer, "$.items[0].found")).startsWith("Walk to the Lighthouse");
    }

    // Names

    @Test
    void aLinkWithItsOwnNameShowsWhereItLeads() throws Exception {
        String id = create(SearchKind.LINK);
        jdbc.sql("UPDATE shared_items SET name = 'summer-plan' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        for (String typed : List.of("summer", "goa trip", codeOf(id))) {
            assertThat(idsIn(find(typed))).containsExactly(id);
        }

        String answer = find("trip");
        assertThat(JsonPath.<String>read(answer, "$.items[0].name")).isEqualTo("summer-plan");
        assertThat(JsonPath.<String>read(answer, "$.items[0].found")).isEqualTo("https://a.example/goa-trip");
    }

    @Test
    void namesAnItemWithoutATitleByWhatItHas() throws Exception {
        create("/api/v1/texts", Map.of("content", "Meet  at the\nlighthouse"), "$.id");
        assertThat(firstName("lighthouse")).isEqualTo("Meet at the lighthouse");

        jdbc.sql("INSERT INTO bookmarks (account_id, url) VALUES (?, 'https://www.hotel.example/rooms/')")
                .param(asha.id())
                .update();
        assertThat(firstName("hotel rooms")).isEqualTo("hotel.example/rooms");
    }

    @Test
    void neverFindsTheSecretItself() throws Exception {
        create(SearchKind.SECRET);

        assertThat(idsIn(find("xxx"))).isEmpty();
    }

    // The order and the pages

    @Test
    void namesComeFirstAndThenTheNewest() throws Exception {
        String onlyInText = createNote("Plan", "The trip to Goa");
        String oldName = create(SearchKind.FILE);
        String newName = create(SearchKind.TASK);
        String newText = createNote("Ideas", "Goa, a trip by train");

        assertThat(idsIn(find("goa trip"))).containsExactly(newName, oldName, newText, onlyInText);
    }

    /** Many items can have the same time. */
    @Test
    void showsEveryItemExactlyOnceOnAllPages() throws Exception {
        jdbc.sql("""
                        INSERT INTO notes (id, account_id, title, content, text, changed_at)
                        SELECT uuidv4(), ?, CASE WHEN n % 3 = 0 THEN 'Goa' END, '{}', 'goa',
                            date_trunc('day', now()) - n % 4 * interval '1 day'
                        FROM generate_series(1, 25) n
                        """).param(asha.id()).update();
        jdbc.sql("""
                        INSERT INTO tasks (id, account_id, title, description, created_at)
                        SELECT uuidv4(), ?, CASE WHEN n % 3 = 0 THEN 'Goa' ELSE 'Pack' END, 'goa',
                            date_trunc('day', now()) - n % 4 * interval '1 day'
                        FROM generate_series(1, 20) n
                        """).param(asha.id()).update();

        var ids = new ArrayList<String>();
        var sizes = new ArrayList<Integer>();
        String cursor = null;

        do {
            String page = find("goa", cursor);
            ids.addAll(idsIn(page));
            sizes.add(idsIn(page).size());
            cursor = JsonPath.read(page, "$.nextCursor");
        } while (cursor != null);

        assertThat(ids).hasSize(45).doesNotHaveDuplicates();
        assertThat(sizes).containsExactly(20, 20, 5);
    }

    @Test
    void theNextPageWorksAfterTheLastItemIsGone() throws Exception {
        jdbc.sql("INSERT INTO tasks (account_id, title) SELECT ?, 'Goa' FROM generate_series(1, 21)")
                .param(asha.id())
                .update();

        String first = find("goa");
        jdbc.sql("DELETE FROM tasks WHERE id = ?")
                .param(UUID.fromString(idsIn(first).getLast()))
                .update();

        String second = find("goa", JsonPath.read(first, "$.nextCursor"));
        assertThat(idsIn(second)).hasSize(1).doesNotContainAnyElementsOf(idsIn(first));
    }

    // Filters

    @ParameterizedTest
    @EnumSource
    void showsOnlyTheChosenKind(SearchKind kind) throws Exception {
        for (SearchKind each : SearchKind.values()) {
            create(each);
        }

        String answer = textOf(postJson("/api/v1/search", Map.of("words", "goa", "kind", kind)));

        assertThat(JsonPath.<List<String>>read(answer, "$.items[*].kind")).containsExactly(kind.name());
    }

    @ParameterizedTest
    @CsvSource({"WEEK, 6 days 23 hours, 7 days 1 hour", "MONTH, 29 days, 31 days", "YEAR, 364 days, 366 days"})
    void showsOnlyTheChosenPeriod(String period, String inside, String outside) throws Exception {
        String sql = """
                INSERT INTO tasks (account_id, title, created_at) VALUES (:accountId, 'Goa ' || :age, now() - CAST(:age AS INTERVAL))
                """;

        for (String age : List.of(inside, outside)) {
            jdbc.sql(sql).param("accountId", asha.id()).param("age", age).update();
        }

        String answer = textOf(postJson("/api/v1/search", Map.of("words", "goa", "period", period)));

        assertThat(JsonPath.<List<String>>read(answer, "$.items[*].name")).containsExactly("Goa " + inside);
        assertThat(idsIn(find("goa"))).hasSize(2);
    }

    @Test
    void refusesAWrongFilter() throws Exception {
        for (String filter : List.of("kind", "period")) {
            postJson("/api/v1/search", Map.of("words", "goa", filter, "PHOTO"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value(filter));
        }
    }

    // What the user types

    @ParameterizedTest
    @ValueSource(strings = {"'", "!!!", "' | '", "%", ":*"})
    void onlySignsFindNothing(String typed) throws Exception {
        create(SearchKind.TASK);

        assertThat(idsIn(find(typed))).isEmpty();
    }

    /** A part of our query language must be only text. */
    @ParameterizedTest
    @ValueSource(strings = {"delhi' | 'goa", "delhi | goa", "goa & !trip", "x\\'); --"})
    void nobodyCanChangeTheQuery(String typed) throws Exception {
        create(SearchKind.LINK);

        search(typed, null).andExpect(status().isOk());
        assertThat(idsIn(find("delhi' | 'goa"))).isEmpty();
    }

    /** For a list where the user chooses something. */
    @Test
    void showsTheNewestItemsWithoutWords() throws Exception {
        jdbc.sql("""
                        INSERT INTO tasks (account_id, title, created_at)
                        SELECT ?, 'Task ' || n, now() - n * interval '1 hour' FROM generate_series(1, 21) n
                        """).param(asha.id()).update();

        search(" ", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.items[0].name").value("Task 1"))
                .andExpect(jsonPath("$.items[0].found").value(nullValue()))
                .andExpect(jsonPath("$.nextCursor").isNotEmpty());
    }

    @Test
    void refusesLongWords() throws Exception {
        search("a".repeat(101), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("words"));

        search("म".repeat(100), null).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"goa", "__", "true_2026-12-28T10:00:00Z", "true_goa_019b0000-0000-7000-8000-000000000000"})
    void refusesAWrongCursor(String cursor) throws Exception {
        search("goa", cursor)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("cursor"));
    }

    @Test
    void theWordsAreNeverInOurLogs(CapturedOutput output) throws Exception {
        find("moonlight");
        search("moonlight".repeat(12), null).andExpect(status().isBadRequest());
        search("moonlight", "goa").andExpect(status().isBadRequest());

        assertThat(output).doesNotContainIgnoringCase("moonlight");
    }

    @Test
    void stopsAProgramThatSearchesAllTheTime() throws Exception {
        var limit = new RateLimit("search", 1800, Duration.ofHours(1));

        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        search("goa", null)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    /** The database has a limit for the words of one text. The longest shared text must stay below it. */
    @Test
    void findsAWordAtTheEndOfTheLongestText() throws Exception {
        var words = new StringBuilder();

        for (int number = 0; words.length() < 99_980; number++) {
            words.append((char) ('一' + number % 200))
                    .append((char) ('一' + number / 200))
                    .append(' ');
        }

        String id = create("/api/v1/texts", Map.of("content", words.substring(0, 99_980) + " lighthouse"), "$.id");

        assertThat(idsIn(find("lighthouse"))).containsExactly(id);
    }

    // Requests

    private String find(String typed) throws Exception {
        return find(typed, null);
    }

    private String find(String typed, String cursor) throws Exception {
        return textOf(search(typed, cursor).andExpect(status().isOk()));
    }

    private ResultActions search(String typed, String cursor) throws Exception {
        var body = new HashMap<String, String>();
        body.put("words", typed);
        body.put("cursor", cursor);

        return postJson("/api/v1/search", body);
    }

    private String firstName(String typed) throws Exception {
        return JsonPath.read(find(typed), "$.items[0].name");
    }

    private String codeOf(String linkId) {
        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?")
                .param(UUID.fromString(linkId))
                .query(String.class)
                .single();
    }

    /** The collections first, and then the single items. */
    private static List<String> idsIn(String page) {
        return JsonPath.read(page, "$..id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private ResultActions postJson(String address, Map<String, ?> body) throws Exception {
        return mvc.perform(post(address)
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonMapper.shared().writeValueAsString(body))
                .with(asha));
    }

    // One item of each kind, with the name "Trip to Goa" and the text "Walk to the Lighthouse"

    private static String addressOf(SearchKind kind) {
        return switch (kind) {
            case COLLECTION -> "/api/v1/collections";
            case NOTE -> "/api/v1/notes";
            case TASK -> "/api/v1/tasks";
            case BOOKMARK -> "/api/v1/bookmarks";
            case FILE -> "/api/v1/files";
            case LINK -> "/api/v1/links";
            case TEXT -> "/api/v1/texts";
            case SECRET -> "/api/v1/secrets";
        };
    }

    private String create(SearchKind kind) throws Exception {
        String name = "Trip to Goa";
        String text = "Walk to the Lighthouse";
        String address = addressOf(kind);

        return switch (kind) {
            case COLLECTION -> create(address, Map.of("name", name, "description", text), "$.id");
            case NOTE -> createNote(name, text);
            case TASK -> create(address, Map.of("title", name, "description", text), "$.id");
            case BOOKMARK -> createBookmark(name, text);
            case FILE -> uploadFile(name);
            case LINK -> create(address, Map.of("targetUrl", "https://a.example/goa-trip"), "$.id");
            case TEXT -> create(address, Map.of("title", name, "content", text), "$.id");
            case SECRET -> create(address, Map.of("label", name, "encryptedText", "x".repeat(60)), "$.id");
        };
    }

    private String createNote(String title, String text) throws Exception {
        var paragraph = Map.of("type", "paragraph", "content", List.of(Map.of("type", "text", "text", text)));
        var content = Map.of("type", "doc", "content", List.of(paragraph));

        return create("/api/v1/notes", Map.of("title", title, "content", content), "$.id");
    }

    /** With a title, so nobody opens the website. */
    private String createBookmark(String title, String description) throws Exception {
        String id =
                create("/api/v1/bookmarks", Map.of("url", "https://a.example/hotel", "title", title), "$.bookmark.id");

        jdbc.sql("UPDATE bookmarks SET description = ? WHERE id = ?")
                .params(description, UUID.fromString(id))
                .update();

        return id;
    }

    private String uploadFile(String name) throws Exception {
        var file = new MockMultipartFile("file", name, "text/plain", new byte[] {1, 2, 3});

        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/files").file(file).with(asha))), "$.id");
    }

    private String create(String address, Map<String, ?> body, String idPath) throws Exception {
        return JsonPath.read(textOf(postJson(address, body).andExpect(status().is2xxSuccessful())), idPath);
    }
}
