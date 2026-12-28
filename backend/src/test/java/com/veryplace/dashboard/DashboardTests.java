package com.veryplace.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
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

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class DashboardTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @Test
    void showsAFewItemsOfEachKind() throws Exception {
        String today = today("UTC").toString();
        createTask("Pack", today, "09:30");
        create("/api/v1/notes", """
                {"title": "Plan", "content": {"type": "doc", "content": [
                    {"type": "paragraph", "content": [{"type": "text", "text": "Hotel and train"}]}
                ]}}
                """);
        create("/api/v1/bookmarks", "{\"url\": \"https://a.example/goa\", \"title\": \"Goa hotel\"}");
        create("/api/v1/links", "{\"targetUrl\": \"https://a.example/trip\", \"maxOpens\": 10}");

        show().andExpect(jsonPath("$.tasks[0].title").value("Pack"))
                .andExpect(jsonPath("$.tasks[0].due.date").value(today))
                .andExpect(jsonPath("$.tasks[0].due.time").value("09:30"))
                .andExpect(jsonPath("$.notes[0].title").value("Plan"))
                .andExpect(jsonPath("$.notes[0].preview").value("Hotel and train"))
                .andExpect(jsonPath("$.bookmarks[0].title").value("Goa hotel"))
                .andExpect(jsonPath("$.bookmarks[0].url").value("https://a.example/goa"))
                .andExpect(jsonPath("$.bookmarks[0].lookingUp").value(false))
                .andExpect(jsonPath("$.links[0].targetUrl").value("https://a.example/trip"))
                .andExpect(jsonPath("$.links[0].openCount").value(0))
                .andExpect(jsonPath("$.links[0].maxOpens").value(10));
    }

    @Test
    void aNewUserSeesEmptyLists() throws Exception {
        for (String kind : List.of("tasks", "notes", "bookmarks", "links")) {
            show().andExpect(jsonPath("$." + kind).isEmpty());
        }
    }

    @Test
    void neverShowsTheItemsOfAnotherUser() throws Exception {
        createOneOfEach();

        asha = users.createAndLogIn();

        aNewUserSeesEmptyLists();
    }

    @Test
    void neverShowsADeletedItem() throws Exception {
        for (String address : createOneOfEach()) {
            mvc.perform(delete(address).with(asha)).andExpect(status().isNoContent());
        }

        aNewUserSeesEmptyLists();
    }

    @Test
    void showsAtMostFiveItemsAndTheNewestFirst() throws Exception {
        for (String sql : List.of(
                "INSERT INTO tasks (account_id, title, due_on) SELECT ?, n, current_date + (n - 3) FROM"
                        + " generate_series(1, 7) n",
                "INSERT INTO notes (account_id, title, content, text, pinned, changed_at) SELECT ?, n, '{}', '', n = 1,"
                        + " now() - n * interval '1 hour' FROM generate_series(1, 7) n",
                "INSERT INTO bookmarks (account_id, title, url, created_at) SELECT ?, n, 'https://a.example/' || n,"
                        + " now() - n * interval '1 hour' FROM generate_series(1, 7) n")) {
            jdbc.sql(sql).param(asha.id()).update();
        }

        for (int number = 7; number > 0; number--) {
            create("/api/v1/links", "{\"targetUrl\": \"https://a.example/%d\"}".formatted(number));
        }

        String dashboard = textOf(show());

        for (String kind : List.of("tasks", "notes", "bookmarks")) {
            assertThat(JsonPath.<List<String>>read(dashboard, "$.%s[*].title".formatted(kind)))
                    .as(kind)
                    .containsExactly("1", "2", "3", "4", "5");
        }

        assertThat(JsonPath.<List<String>>read(dashboard, "$.links[*].targetUrl"))
                .containsExactly(
                        "https://a.example/1",
                        "https://a.example/2",
                        "https://a.example/3",
                        "https://a.example/4",
                        "https://a.example/5");
    }

    /** One of these two zones always has another day than UTC. */
    @ParameterizedTest
    @ValueSource(strings = {"Pacific/Kiritimati", "Pacific/Pago_Pago"})
    void showsOpenTasksUntilOneWeekFromTodayWhereTheUserIs(String zone) throws Exception {
        mvc.perform(json(patch("/api/v1/accounts/me/settings"), "{\"timeZone\": \"%s\"}".formatted(zone))
                        .with(asha))
                .andExpect(status().isOk());
        LocalDate today = today(zone);

        createTask("Late", today.minusDays(40).toString(), null);
        createTask("Next week", today.plusDays(7).toString(), null);
        createTask("Later", today.plusDays(8).toString(), null);
        createTask("Today", today.toString(), null);
        create("/api/v1/tasks", "{\"title\": \"Some day\"}");
        String done = createTask("Done", today.toString(), null);
        mvc.perform(json(patch(done), "{\"done\": true}").with(asha)).andExpect(status().isOk());

        assertThat(JsonPath.<List<String>>read(textOf(show()), "$.tasks[*].title"))
                .containsExactly("Late", "Today", "Next week");
    }

    @Test
    void showsOnlyLinksThatPeopleCanOpen() throws Exception {
        String off = create("/api/v1/links", "{\"targetUrl\": \"https://a.example/off\"}");
        create("/api/v1/links", "{\"targetUrl\": \"https://a.example/on\"}");

        jdbc.sql("UPDATE shared_items SET turned_off_at = now() WHERE id = CAST(? AS UUID)")
                .param(off.substring(off.lastIndexOf('/') + 1))
                .update();

        assertThat(JsonPath.<List<String>>read(textOf(show()), "$.links[*].targetUrl"))
                .containsExactly("https://a.example/on");
    }

    private ResultActions show() throws Exception {
        return mvc.perform(get("/api/v1/dashboard").with(asha)).andExpect(status().isOk());
    }

    /** Returns the addresses of the items. */
    private List<String> createOneOfEach() throws Exception {
        return List.of(
                createTask("Pack", today("UTC").toString(), null),
                create("/api/v1/notes", "{\"title\": \"Plan\"}"),
                create("/api/v1/bookmarks", "{\"url\": \"https://a.example/goa\", \"title\": \"Goa hotel\"}"),
                create("/api/v1/links", "{\"targetUrl\": \"https://a.example/trip\"}"));
    }

    private String createTask(String title, String date, String time) throws Exception {
        String due = time == null
                ? "{\"date\": \"%s\"}".formatted(date)
                : "{\"date\": \"%s\", \"time\": \"%s\"}".formatted(date, time);

        return create("/api/v1/tasks", "{\"title\": \"%s\", \"due\": %s}".formatted(title, due));
    }

    /** Returns the address of the item. */
    private String create(String address, String body) throws Exception {
        String answer = textOf(mvc.perform(json(post(address), body).with(asha)).andExpect(status().is2xxSuccessful()));
        String idPath = address.endsWith("bookmarks") ? "$.bookmark.id" : "$.id";

        return address + "/" + JsonPath.read(answer, idPath);
    }

    private static LocalDate today(String zone) {
        return LocalDate.now(ZoneId.of(zone));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
