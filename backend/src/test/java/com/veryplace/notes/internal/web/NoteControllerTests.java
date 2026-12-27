package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a note of another user.
 *
 * <p>{@code NoteReaderTests} checks which parts a note can have.
 */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NoteControllerTests {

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

    // Create

    @Test
    void createsANote() throws Exception {
        UUID id = UUID.randomUUID();

        create("{\"id\": \"%s\", \"title\": \"  Trip\\nto Goa \", \"content\": %s}".formatted(id, text("Meet at 9")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.title").value("Trip to Goa"))
                .andExpect(jsonPath("$.content.type").value("doc"))
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("Meet at 9"))
                .andExpect(jsonPath("$.pinned").value(false))
                .andExpect(jsonPath("$.version").value(1));

        show(id.toString())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trip to Goa"))
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("Meet at 9"));
    }

    @Test
    void aNoteNeedsNothing() throws Exception {
        create("{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.content.content[0].type").value("paragraph"));
    }

    /** The browser sends a new note again when the first answer got lost. */
    @Test
    void neverSavesTheSameNoteTwoTimes() throws Exception {
        String id = createNote("Trip", "one");

        create("{\"id\": \"%s\", \"title\": \"Other\"}".formatted(id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOTE_EXISTS"));

        show(id).andExpect(jsonPath("$.title").value("Trip"));
    }

    @Test
    void nobodyTakesOverANoteWithItsId() throws Exception {
        String id = createNote("Trip", "private words");
        TestUser ravi = users.createAndLogIn();

        mvc.perform(json(post(ADDRESS), "{\"id\": \"%s\"}".formatted(id)).with(ravi))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("private words"))));

        mvc.perform(get(ADDRESS + "/" + id).with(ravi)).andExpect(status().isNotFound());
        show(id).andExpect(jsonPath("$.title").value("Trip"));
    }

    @Test
    void refusesAPartThatIsNotSafe() throws Exception {
        create("{\"content\": {\"type\": \"doc\", \"content\": [{\"type\": \"iframe\"}]}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_NOTE"));

        list("").andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void refusesANoteThatIsTooLong() throws Exception {
        create("{\"title\": \"%s\"}".formatted("a".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));
        create("{\"title\": \"%s\"}".formatted("a".repeat(200))).andExpect(status().isCreated());

        create("{\"content\": %s}".formatted(text("a".repeat(100_001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NOTE_TOO_LONG"));
        create("{\"content\": %s}".formatted(text("a".repeat(100_000)))).andExpect(status().isCreated());
    }

    /** Every character has 4 bytes here, so the request is much longer than the text. */
    @Test
    void theLongestNoteFitsIntoOneRequest() throws Exception {
        String id = createNote(null, "🌴".repeat(50_000));

        show(id).andExpect(jsonPath("$.content.content[0].content[0].text").value("🌴".repeat(50_000)));
    }

    // List

    @Test
    void showsAnEmptyList() throws Exception {
        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void theListHasOnlyTheStartOfTheText() throws Exception {
        createNote("Trip", "a".repeat(300));

        list("").andExpect(jsonPath("$.items[0].title").value("Trip"))
                .andExpect(jsonPath("$.items[0].preview").value("a".repeat(200)))
                .andExpect(jsonPath("$.items[0].content").doesNotExist());
    }

    @Test
    void showsPinnedNotesFirstAndThenTheLastChangedOnes() throws Exception {
        String oldest = createNote("oldest", "");
        String middle = createNote("middle", "");
        String newest = createNote("newest", "");

        list("").andExpect(jsonPath("$.items[*].id", contains(newest, middle, oldest)));

        write(middle, "{\"version\": 1, \"content\": %s}".formatted(text("new")));
        list("").andExpect(jsonPath("$.items[*].id", contains(middle, newest, oldest)));

        pin(oldest, true).andExpect(status().isOk());
        list("").andExpect(jsonPath("$.items[*].id", contains(oldest, middle, newest)));

        // Without the pin, it goes back to its old place, because nobody changed its text.
        pin(oldest, false);
        list("").andExpect(jsonPath("$.items[*].id", contains(middle, newest, oldest)));
    }

    /** The pages must not lose a note at the border between pinned and normal ones. */
    @Test
    void showsEveryNoteExactlyOnceOnThePages() throws Exception {
        var ids = new ArrayList<String>();

        for (int i = 0; i < 45; i++) {
            ids.add(createNote("note " + i, ""));
        }

        // Some of them have exactly the same time.
        jdbc.sql("UPDATE notes SET changed_at = date_trunc('day', changed_at) WHERE account_id = ? AND title LIKE '%1'")
                .param(asha.id())
                .update();
        for (String id : ids.subList(3, 25)) {
            pin(id, true);
        }

        String first = textOf(list(""));
        String second = textOf(list("?cursor=" + JsonPath.read(first, "$.nextCursor")));
        String third = textOf(list("?cursor=" + JsonPath.read(second, "$.nextCursor")));

        var shown = new ArrayList<String>();
        List.of(first, second, third).forEach(page -> shown.addAll(JsonPath.read(page, "$.items[*].id")));

        assertThat(shown).containsExactlyInAnyOrderElementsOf(ids);
        assertThat(JsonPath.<Object>read(third, "$.nextCursor")).isNull();
    }

    @Test
    void theNoteOfAnotherUserIsNoCursor() throws Exception {
        String id = createNote("Trip", "");
        TestUser ravi = users.createAndLogIn();
        mvc.perform(json(post(ADDRESS), "{}").with(ravi)).andExpect(status().isCreated());

        mvc.perform(get(ADDRESS + "?cursor=" + id).with(ravi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()));
    }

    // Write

    @Test
    void savesANewText() throws Exception {
        String id = createNote("Trip", "one");

        write(id, "{\"version\": 1, \"title\": \"Goa\", \"content\": %s}".formatted(text("two")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.changedAt").exists());

        show(id).andExpect(jsonPath("$.title").value("Goa"))
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("two"))
                .andExpect(jsonPath("$.version").value(2));
        list("").andExpect(jsonPath("$.items[0].preview").value("two"));
    }

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        String id = createNote("Trip", "one");

        write(id, "{\"version\": 1, \"content\": %s}".formatted(text("two")));
        show(id).andExpect(jsonPath("$.title").value("Trip"));

        write(id, "{\"version\": 2, \"title\": null}")
                .andExpect(jsonPath("$.version").value(3));
        show(id).andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("two"));
    }

    /** The most important rule of this module: a text from another device is never lost. */
    @Test
    void neverOverwritesANewerText() throws Exception {
        String id = createNote("Trip", "one");
        write(id, "{\"version\": 1, \"content\": %s}".formatted(text("from the phone")));

        write(id, "{\"version\": 1, \"content\": %s}".formatted(text("from the laptop")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOTE_CHANGED"));

        show(id).andExpect(jsonPath("$.content.content[0].content[0].text").value("from the phone"))
                .andExpect(jsonPath("$.version").value(2));
    }

    @Test
    void onlyOneOfManyWritersAtTheSameMomentWins() throws Exception {
        String id = createNote("Trip", "one");

        List<CompletableFuture<Integer>> writers = IntStream.range(0, 8)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> statusOfWriting(id, "writer " + i)))
                .toList();
        List<Integer> answers = writers.stream().map(CompletableFuture::join).toList();

        assertThat(Collections.frequency(answers, 200)).isEqualTo(1);
        assertThat(Collections.frequency(answers, 409)).isEqualTo(7);
        show(id).andExpect(jsonPath("$.version").value(2));
    }

    /** The answer can get lost on the way. Then the browser sends the same text again, with the old version. */
    @Test
    void theSameTextAgainIsFine() throws Exception {
        String id = createNote("Trip", "one");
        String body = "{\"version\": 1, \"title\": \"Goa\", \"content\": %s}".formatted(text("two"));
        write(id, body);

        write(id, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));
    }

    /** A new format is a change too, although the words are the same. */
    @Test
    void savesANewFormat() throws Exception {
        String id = createNote("Trip", "one");
        String bold = text("one").replace("\"text\": \"one\"", "\"text\": \"one\", \"marks\": [{\"type\": \"bold\"}]");

        write(id, "{\"version\": 1, \"content\": %s}".formatted(bold))
                .andExpect(jsonPath("$.version").value(2));

        show(id).andExpect(jsonPath("$.content.content[0].content[0].marks[0].type")
                .value("bold"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"title\": \"Goa\"}", "{\"version\": null}", "{\"version\": \"1\"}"})
    void aNewTextNeedsTheVersion(String body) throws Exception {
        String id = createNote("Trip", "one");

        write(id, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("version"));

        show(id).andExpect(jsonPath("$.title").value("Trip"));
    }

    @Test
    void refusesAContentThatIsNull() throws Exception {
        String id = createNote("Trip", "one");

        write(id, "{\"version\": 1, \"content\": null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_NOTE"));
    }

    // Pin

    /** Otherwise a pin on the phone would stop the laptop from saving. */
    @Test
    void aPinIsNoNewText() throws Exception {
        String id = createNote("Trip", "one");
        String changedAt = JsonPath.read(textOf(show(id)), "$.changedAt");

        pin(id, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pinned").value(true))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.changedAt").value(changedAt));
    }

    // Trash

    @Test
    void aDeletedNoteIsGoneUntilItsOwnerRestoresIt() throws Exception {
        String id = createNote("Trip", "one");
        String other = createNote("Other", "");

        mvc.perform(delete(ADDRESS + "/" + id).with(asha)).andExpect(status().isNoContent());

        assertGone(show(id));
        assertGone(write(id, "{\"version\": 1, \"title\": \"Goa\"}"));
        assertGone(pin(id, true));
        assertGone(mvc.perform(delete(ADDRESS + "/" + id).with(asha)));
        list("").andExpect(jsonPath("$.items[*].id", contains(other)));

        restore(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trip"))
                .andExpect(jsonPath("$.version").value(1));
        list("").andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void restoringTwoTimesIsFine() throws Exception {
        String id = createNote("Trip", "one");
        mvc.perform(delete(ADDRESS + "/" + id).with(asha));

        restore(id).andExpect(status().isOk());
        restore(id).andExpect(status().isOk());
    }

    /** From then on, the job may delete the note at any moment. */
    @Test
    void nobodyRestoresANoteAfter30Days() throws Exception {
        String id = createNote("Trip", "one");
        jdbc.sql("UPDATE notes SET deleted_at = now() - INTERVAL '30 days 1 minute' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        assertGone(restore(id));
    }

    /** Both requests read the note before the other one saves it. A new text must not bring the note back. */
    @Test
    void aNewTextNeverBringsADeletedNoteBack() throws Exception {
        for (int i = 0; i < 20; i++) {
            String id = createNote("Trip", "one");

            var writing = CompletableFuture.runAsync(() -> statusOfWriting(id, "two"));
            var deleting = CompletableFuture.runAsync(
                    () -> run(() -> mvc.perform(delete(ADDRESS + "/" + id).with(asha))));
            CompletableFuture.allOf(writing, deleting).join();

            assertGone(show(id));
        }
    }

    // Limits

    @Test
    void stopsAProgramThatCreatesTooManyNotes() throws Exception {
        RateLimit limit = new RateLimit("note-new", 300, Duration.ofHours(1));

        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        create("{}")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    private static void assertGone(ResultActions answer) throws Exception {
        answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOTE_NOT_FOUND"));
    }

    private String createNote(String title, String text) throws Exception {
        String titleJson = title == null ? "null" : "\"" + title + "\"";
        String body = "{\"title\": %s, \"content\": %s}".formatted(titleJson, text(text));

        return JsonPath.read(textOf(create(body).andExpect(status().isCreated())), "$.id");
    }

    /** A note with one paragraph. */
    private static String text(String text) {
        return text.isEmpty()
                ? "{\"type\": \"doc\", \"content\": [{\"type\": \"paragraph\"}]}"
                : "{\"type\": \"doc\", \"content\": [{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\", \"text\": \"%s\"}]}]}"
                        .formatted(text);
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(json(post(ADDRESS), body).with(asha));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(ADDRESS + query).with(asha));
    }

    private ResultActions show(String id) throws Exception {
        return mvc.perform(get(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions write(String id, String body) throws Exception {
        return mvc.perform(json(patch(ADDRESS + "/" + id + "/text"), body).with(asha));
    }

    private int statusOfWriting(String id, String text) {
        try {
            return write(id, "{\"version\": 1, \"content\": %s}".formatted(text(text)))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ResultActions pin(String id, boolean pinned) throws Exception {
        return mvc.perform(json(patch(ADDRESS + "/" + id), "{\"pinned\": %s}".formatted(pinned))
                .with(asha));
    }

    private ResultActions restore(String id) throws Exception {
        return mvc.perform(post(ADDRESS + "/" + id + "/restore").with(asha));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private static void run(Request request) {
        try {
            request.send();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private interface Request {

        void send() throws Exception;
    }
}
