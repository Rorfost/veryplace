package com.veryplace.account.internal.securityhistory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class SecurityHistoryControllerTests {

    private static final String FIREFOX_ON_LINUX =
            "Mozilla/5.0 (X11; Linux x86_64; rv:146.0) Gecko/20100101 Firefox/146.0";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn(FIREFOX_ON_LINUX);
    }

    @Test
    void showsWhatHappenedNewestFirst() throws Exception {
        users.logInAgain(user, "Something unknown");
        insert(user, 1);

        var answer = show("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].kind")
                        .value(contains("LOGGED_OUT", "LOGGED_IN_WITH_PASSWORD", "LOGGED_IN_WITH_PASSWORD")))
                .andExpect(jsonPath("$.items[1].browser").isEmpty())
                .andExpect(jsonPath("$.items[1].system").isEmpty())
                .andExpect(jsonPath("$.items[2].browser").value("Firefox"))
                .andExpect(jsonPath("$.items[2].system").value("Linux"))
                .andExpect(jsonPath("$.nextCursor").isEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(Instant.parse(JsonPath.read(answer, "$.items[2].createdAt")))
                .isBetween(Instant.now().minus(Duration.ofMinutes(1)), Instant.now());
    }

    @Test
    void showsOnlyTheEntriesOfTheUser() throws Exception {
        var someoneElse = users.createAndLogIn();
        insert(someoneElse, 30);
        var cursor = nextCursor(
                mvc.perform(get("/api/v1/accounts/me/security-events").with(someoneElse)));

        show("").andExpect(jsonPath("$.items", hasSize(1)));
        // Also with the cursor of another user. The entry of this user is older than all of the other ones.
        show("?cursor=" + cursor).andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void showsEveryEntryOnceOnPagesOfTwenty() throws Exception {
        // Together with the login, these are three pages, and the last one is full.
        insert(user, 59);

        var pages = new ArrayList<List<String>>();
        String cursor = null;

        do {
            var page = show(cursor == null ? "" : "?cursor=" + cursor);
            pages.add(JsonPath.read(contentOf(page), "$.items[*].id"));
            cursor = nextCursor(page);
        } while (cursor != null);

        assertThat(pages).hasSize(3).allSatisfy(page -> assertThat(page).hasSize(20));

        var saved = jdbc.sql("SELECT id FROM security_events WHERE account_id = ? ORDER BY id DESC")
                .param(user.id())
                .query(UUID.class)
                .list();
        assertThat(pages.stream().flatMap(List::stream).map(UUID::fromString)).containsExactlyElementsOf(saved);
    }

    // With page numbers, a new entry would push an old one to the next page, and the user would see it twice.
    @Test
    void aNewEntryDoesNotMoveTheNextPage() throws Exception {
        insert(user, 25);
        var first = show("");
        insert(user, 3);

        var second = show("?cursor=" + nextCursor(first)).andExpect(jsonPath("$.items", hasSize(6)));

        assertThat(JsonPath.<List<String>>read(contentOf(second), "$.items[*].id"))
                .doesNotContainAnyElementsOf(JsonPath.<List<String>>read(contentOf(first), "$.items[*].id"));
    }

    @Test
    void refusesABrokenCursor() throws Exception {
        show("?cursor=2")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("cursor"));
    }

    // Helpers

    private ResultActions show(String query) throws Exception {
        return mvc.perform(get("/api/v1/accounts/me/security-events" + query).with(user));
    }

    private void insert(TestUser owner, int count) {
        jdbc.sql("""
                        INSERT INTO security_events (id, account_id, kind, created_at)
                        SELECT uuidv7(), ?, 'LOGGED_OUT', now() FROM generate_series(1, ?)
                        """).params(owner.id(), count).update();
    }

    private static String nextCursor(ResultActions page) throws Exception {
        return JsonPath.read(contentOf(page), "$.nextCursor");
    }

    private static String contentOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
