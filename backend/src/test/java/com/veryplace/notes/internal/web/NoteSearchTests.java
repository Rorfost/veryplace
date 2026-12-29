package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** Finds notes by their words. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NoteSearchTests {

    private static final String ADDRESS = "/api/v1/notes";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @ParameterizedTest
    @CsvSource({
        "goa, true",
        "GOA, true",
        "pack, true",
        "goa hotel, true",
        "hotel goa, true",
        "trip mumbai, false",
        // Only the beginning of a word.
        "oa, false",
        "view, true",
        "sea-view, true",
        "example.com, true",
        "204, true",
        "नोट्स, true",
        "मीटिं, true",
        "ઘર, true",
        "école, true"
    })
    void findsAllWords(String typed, boolean isFound) throws Exception {
        createNote("Goa trip", "Packing: hotel Sea/View, room 204, example.com, ÉCOLE\nमीटिंग के नोट्स\nઘર");

        assertThat(find(typed)).hasSize(isFound ? 1 : 0);
    }

    /** A part of our query language must be only text. */
    @ParameterizedTest
    @ValueSource(
            strings = {"'", "\\", "!!!", "' | '", "a' | 'b", "%", "()", "goa & !trip", "goa <-> trip", ":*", "“goa”"})
    void signsAreOnlySigns(String typed) throws Exception {
        String goa = createNote("Goa trip", "Packing list");
        createNote("Other", "Something else");

        assertThat(find(typed)).isSubsetOf(goa);
    }

    /** The database cannot read these two: the character with the number 0, and half of an emoji. */
    @ParameterizedTest
    @ValueSource(strings = {"goa\u0000", "go\ud83da"})
    void leavesOutBrokenCharacters(String typed) throws Exception {
        String goa = createNote("Goa trip", "Packing list");

        assertThat(find(typed)).containsExactly(goa);
    }

    @Test
    void emptyWordsShowAllNotes() throws Exception {
        createNote("Goa trip", "Packing list");

        assertThat(find("  ")).hasSize(1);
    }

    @Test
    void refusesALongSearch() throws Exception {
        search("a".repeat(101)).andExpect(status().isBadRequest());
        search("म".repeat(100)).andExpect(status().isOk());
    }

    @Test
    void titlesComeFirstAndThenTheNewest() throws Exception {
        String oldTitle = createNote("Goa trip", "Packing");
        String oldText = createNote("Places", "Mumbai, Goa trip");
        String halfInTitle = createNote("Goa", "Everything for the trip");
        String newTitle = createNote("Trip to Goa", "Hotel");
        pin(oldText);

        assertThat(find("goa trip")).containsExactly(newTitle, oldTitle, halfInTitle, oldText);
    }

    @Test
    void showsTheTextAroundTheFoundWord() throws Exception {
        createNote("First", "Goa is nice. " + "word ".repeat(100));
        search("goa").andExpect(jsonPath("$.items[0].found", startsWith("Goa is nice. word")));

        createNote("Second", "word ".repeat(100) + "and the train to Mumbai leaves at nine");
        search("mumbai")
                .andExpect(jsonPath("$.items[0].preview", startsWith("word word")))
                .andExpect(
                        jsonPath("$.items[0].found", startsWith("…word word and the train to Mumbai leaves at nine")));

        // Only the title has it.
        search("second").andExpect(jsonPath("$.items[0].found").isEmpty());
        mvc.perform(get(ADDRESS).with(asha))
                .andExpect(jsonPath("$.items[0].found").isEmpty());
    }

    @Test
    void theFoundWordIsThereAlsoAfterALongOne() throws Exception {
        createNote(null, "word " + "x".repeat(100) + "/goa and more");

        search("goa").andExpect(jsonPath("$.items[0].found", startsWith("…" + "x".repeat(29) + "/goa and more")));
    }

    @Test
    void findsTheNewTextAfterAChange() throws Exception {
        String id = createNote("Trip", "Goa");

        mvc.perform(patch(ADDRESS + "/" + id + "/text")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 1, \"title\": \"Visit\", \"content\": %s}".formatted(text("Mumbai"))))
                .andExpect(status().isOk());

        assertThat(find("visit mumbai")).containsExactly(id);
        assertThat(find("trip")).isEmpty();
        assertThat(find("goa")).isEmpty();
    }

    @Test
    void neverFindsTheTrashOrTheNotesOfOthers() throws Exception {
        String id = createNote("Goa trip", "Packing");
        mvc.perform(delete(ADDRESS + "/" + id).with(asha)).andExpect(status().isNoContent());
        assertThat(find("goa")).isEmpty();

        mvc.perform(post(ADDRESS + "/" + id + "/restore").with(asha)).andExpect(status().isOk());
        assertThat(find("goa")).containsExactly(id);

        asha = users.createAndLogIn();
        assertThat(find("goa")).isEmpty();
    }

    @Test
    void searchesInACollectionAndWithATag() throws Exception {
        createNote("Goa trip", "Packing");

        for (String filter : List.of("collectionId", "tagId")) {
            mvc.perform(get(ADDRESS)
                            .param("search", "goa")
                            .param(filter, UUID.randomUUID().toString())
                            .with(asha))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isEmpty());
        }
    }

    @Test
    void showsEveryFoundNoteOnceInPages() throws Exception {
        jdbc.sql("""
                        INSERT INTO notes (account_id, title, content, text, changed_at)
                        SELECT ?, CASE WHEN n % 3 = 0 THEN 'Goa ' || n END, '{}', 'goa ' || n, now() - n % 5 * interval '1 day'
                        FROM generate_series(1, 45) n
                        """).param(asha.id()).update();

        List<String> found = new ArrayList<>();
        String cursor = "";

        do {
            String page = mvc.perform(get(ADDRESS)
                            .param("search", "goa")
                            .param("cursor", cursor)
                            .with(asha))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            found.addAll(JsonPath.<List<String>>read(page, "$.items[*].title"));
            cursor = JsonPath.read(page, "$.nextCursor");
        } while (cursor != null);

        assertThat(found).hasSize(45);
        assertThat(found.subList(0, 15)).doesNotContainNull().doesNotHaveDuplicates();
        assertThat(found.subList(15, 45)).containsOnlyNulls();
    }

    /** The database has a limit for the words of one text. The longest note must stay below it. */
    @Test
    void findsAWordAtTheEndOfTheLongestNote() throws Exception {
        StringBuilder words = new StringBuilder();

        for (int number = 0; words.length() < 99_990; number++) {
            words.append((char) ('अ' + number % 50))
                    .append((char) ('अ' + number / 50 % 50))
                    .append((char) ('अ' + number / 2500 % 50))
                    .append(' ');
        }

        String id = createNote("Long", words.substring(0, 99_990) + " goa");

        assertThat(find("goa")).containsExactly(id);
    }

    @Test
    void stopsAProgramThatSearchesAllTheTime() throws Exception {
        RateLimit limit = new RateLimit("note-search", 1800, Duration.ofHours(1));

        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        search("goa")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        // The normal list does not count.
        search("").andExpect(status().isOk());
    }

    private List<String> find(String typed) throws Exception {
        String answer = search(typed)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.items[*].id");
    }

    private ResultActions search(String typed) throws Exception {
        return mvc.perform(get(ADDRESS).param("search", typed).with(asha));
    }

    private String createNote(String title, String text) throws Exception {
        String body = title == null
                ? "{\"content\": %s}".formatted(text(text))
                : "{\"title\": \"%s\", \"content\": %s}".formatted(title, text(text));

        String answer = mvc.perform(post(ADDRESS)
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.id");
    }

    private void pin(String noteId) throws Exception {
        mvc.perform(patch(ADDRESS + "/" + noteId)
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pinned\": true}"))
                .andExpect(status().isOk());
    }

    private static String text(String text) {
        return """
                {"type": "doc", "content": [{"type": "paragraph", "content": [{"type": "text", "text": %s}]}]}
                """.formatted(JsonMapper.shared().writeValueAsString(text));
    }
}
