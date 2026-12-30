package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.notes.internal.service.NoteVersionService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NoteVersionTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    PeopleService people;

    @Autowired
    NoteVersionService versions;

    TestUser asha;
    UUID note;

    @BeforeEach
    void createNote() throws Exception {
        asha = users.createAndLogIn();
        note = UUID.fromString(JsonPath.read(
                mvc.perform(post("/api/v1/notes")
                                .with(asha)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\": \"One\"}"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id"));
    }

    @Test
    void keepsOneTextForTenMinutesOfWriting() throws Exception {
        write(asha, "Two");
        write(asha, "Three");
        showVersions().andExpect(jsonPath("$.items", empty()));

        timePasses("10 minutes");
        write(asha, "Four");
        write(asha, "Five");
        showVersions().andExpect(jsonPath("$.items[*].title", contains("Three")));

        timePasses("9 minutes");
        write(asha, "Six");
        showVersions().andExpect(jsonPath("$.items[*].title", contains("Three")));

        timePasses("1 minute");
        write(asha, "Seven");
        showVersions()
                .andExpect(jsonPath("$.items[*].title", contains("Six", "Three")))
                .andExpect(jsonPath("$.items[0].isMine").value(true))
                .andExpect(jsonPath("$.daysKept").value(30));
    }

    @Test
    void keepsALongTextThatIsSuddenlyGone() throws Exception {
        String longText = "a".repeat(200);
        writeText(longText);
        writeText("a".repeat(150));
        showVersions().andExpect(jsonPath("$.items", empty()));

        writeText(longText);
        writeText("b");
        showVersions().andExpect(jsonPath("$.items[*].text", contains(longText)));
    }

    @Test
    void keepsNoEmptyNote() throws Exception {
        write(asha, "");
        timePasses("1 day");
        write(asha, "Two");

        showVersions().andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void bringsAnOldTextBackAndKeepsTheOneFromNow() throws Exception {
        writeText("Meet at 9");
        timePasses("1 hour");
        writeText("Meet at 10");
        String version = firstVersion();

        mvc.perform(get(versionsPath() + "/" + version).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("One"))
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("Meet at 9"));

        bringBack(version)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.content[0].content[0].text").value("Meet at 9"));
        showVersions().andExpect(jsonPath("$.items[*].text", contains("Meet at 10", "Meet at 9")));

        // The same text again changes nothing.
        bringBack(version).andExpect(status().isOk());
        showVersions().andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void saysWhoWroteIt() throws Exception {
        TestUser ravi = editor();

        write(ravi, "From Ravi");
        write(asha, "From Asha");

        // The owner sees both at once, without ten minutes between them.
        showVersions()
                .andExpect(jsonPath("$.items[*].title", contains("From Ravi", "One")))
                .andExpect(jsonPath("$.items[0].isMine").value(false))
                .andExpect(jsonPath("$.items[0].writtenBy.name").value("Test user"))
                .andExpect(jsonPath("$.items[0].writtenBy.email").doesNotExist())
                .andExpect(jsonPath("$.items[1].isMine").value(true));

        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(ravi.id())
                .update();
        showVersions()
                .andExpect(jsonPath("$.items[0].isMine").value(false))
                .andExpect(jsonPath("$.items[0].writtenBy").isEmpty());
    }

    /** Otherwise an editor could write until the text of the owner is gone. */
    @Test
    void theTextBeforeAnotherPersonStaysTheLongest() throws Exception {
        TestUser ravi = editor();
        write(ravi, "Text 0");

        for (int i = 1; i <= NoteVersionService.MAX_VERSIONS + 5; i++) {
            timePasses("10 minutes");
            write(ravi, "Text " + i);
        }

        showVersions()
                .andExpect(jsonPath("$.items", hasSize(NoteVersionService.MAX_VERSIONS)))
                .andExpect(jsonPath("$.items[-1].title").value("One"));
    }

    @Test
    void deletesOneOrAll() throws Exception {
        timePasses("1 hour");
        write(asha, "Two");
        timePasses("1 hour");
        write(asha, "Three");

        String version = firstVersion();
        mvc.perform(delete(versionsPath() + "/" + version).with(asha)).andExpect(status().isNoContent());
        mvc.perform(delete(versionsPath() + "/" + version).with(asha))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOTE_VERSION_NOT_FOUND"));
        showVersions().andExpect(jsonPath("$.items[*].title", contains("One")));

        mvc.perform(delete(versionsPath()).with(asha)).andExpect(status().isNoContent());
        showVersions().andExpect(jsonPath("$.items", empty()));
    }

    /** It counts from the moment when the text was replaced. An old text that was just lost must stay. */
    @Test
    void deletesThemAfterThirtyDays() throws Exception {
        timePasses("90 days");
        write(asha, "Two");
        versions.deleteOld();
        showVersions().andExpect(jsonPath("$.items", hasSize(1)));

        timePasses("30 days");
        versions.deleteOld();
        showVersions().andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void goWithTheNote() throws Exception {
        timePasses("1 hour");
        write(asha, "Two");

        mvc.perform(delete("/api/v1/notes/" + note).with(asha)).andExpect(status().isNoContent());
        showVersions().andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/notes/" + note + "/restore").with(asha)).andExpect(status().isOk());
        showVersions().andExpect(jsonPath("$.items", hasSize(1)));

        jdbc.sql("DELETE FROM notes WHERE id = ?").param(note).update();
        assertThat(jdbc.sql("SELECT count(*) FROM note_versions WHERE note_id = ?")
                        .param(note)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    private TestUser editor() throws Exception {
        TestUser ravi = users.createAndLogIn();
        people.give(asha.id(), AccessKind.NOTE, note, ravi.id(), Right.EDIT);

        return ravi;
    }

    /** Everything that happened gets older. */
    private void timePasses(String time) {
        jdbc.sql("""
                        UPDATE notes SET created_at = created_at - CAST(:time AS INTERVAL),
                            changed_at = changed_at - CAST(:time AS INTERVAL) WHERE id = :note
                        """).param("time", time).param("note", note).update();
        jdbc.sql("UPDATE note_versions SET replaced_at = replaced_at - CAST(? AS INTERVAL) WHERE note_id = ?")
                .params(time, note)
                .update();
    }

    private void write(TestUser user, String title) throws Exception {
        send(user, "\"title\": \"%s\"".formatted(title));
    }

    private void writeText(String text) throws Exception {
        send(asha, """
                "content": {"type": "doc", "content": [
                    {"type": "paragraph", "content": [{"type": "text", "text": "%s"}]}]}
                """.formatted(text));
    }

    private void send(TestUser user, String change) throws Exception {
        int version = jdbc.sql("SELECT version FROM notes WHERE id = ?")
                .param(note)
                .query(Integer.class)
                .single();

        mvc.perform(patch("/api/v1/notes/" + note + "/text")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": %d, %s}".formatted(version, change)))
                .andExpect(status().isOk());
    }

    private ResultActions bringBack(String version) throws Exception {
        return mvc.perform(post(versionsPath() + "/" + version + "/restore").with(asha));
    }

    private ResultActions showVersions() throws Exception {
        return mvc.perform(get(versionsPath()).with(asha));
    }

    private String firstVersion() throws Exception {
        return JsonPath.read(showVersions().andReturn().getResponse().getContentAsString(), "$.items[0].id");
    }

    private String versionsPath() {
        return "/api/v1/notes/" + note + "/versions";
    }
}
