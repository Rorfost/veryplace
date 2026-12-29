package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.Device;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** What owners can do with their links after they created them. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LinkManagementTests {

    private static final String WEBSITE = "https://example.com/goa";
    private static final Visitor VISITOR = new Visitor("192.0.2.1", null, Device.PHONE, false);
    private static final Instant IN_7_DAYS =
            Instant.now().plus(Duration.ofDays(7)).truncatedTo(ChronoUnit.SECONDS);

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    // List

    @Test
    void showsMyLinksAndTheNewestIsFirst() throws Exception {
        var first = create(asha, "");
        var second = create(asha, "");
        create(ravi, "");

        list(asha, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(second.toString()))
                .andExpect(jsonPath("$.items[1].id").value(first.toString()))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void theListIsEmptyBeforeTheFirstLink() throws Exception {
        list(asha, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void showsEverythingAboutALink() throws Exception {
        var username = chooseUsername(asha, "a");
        var link = create(
                asha,
                "\"name\": \"my-trip\", \"password\": \"goa2026\", \"maxOpens\": 10, \"expiresAt\": \"%s\""
                        .formatted(IN_7_DAYS));

        sharing.open(link, "goa2026", VISITOR, () -> "website");

        list(asha, null)
                .andExpect(jsonPath("$.items[0].length()").value(11))
                .andExpect(jsonPath("$.items[0].shortUrl").value("http://localhost:3000/s/" + username + "/my-trip"))
                .andExpect(jsonPath("$.items[0].name").value("my-trip"))
                .andExpect(jsonPath("$.items[0].targetUrl").value(WEBSITE))
                .andExpect(jsonPath("$.items[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.items[0].blockReason").value(nullValue()))
                .andExpect(jsonPath("$.items[0].expiresAt").value(IN_7_DAYS.toString()))
                .andExpect(jsonPath("$.items[0].hasPassword").value(true))
                .andExpect(jsonPath("$.items[0].openCount").value(1))
                .andExpect(jsonPath("$.items[0].maxOpens").value(10))
                .andExpect(content().string(not(containsString("goa2026"))))
                .andExpect(content().string(not(containsString("bcrypt"))));
    }

    @Test
    void oneLinkLooksTheSameAsInTheList() throws Exception {
        var link = create(asha, "\"maxOpens\": 10");

        var inTheList = JsonPath.<Object>read(bodyOf(list(asha, null)), "$.items[0]");

        assertThat(JsonPath.<Object>read(bodyOf(show(asha, link)), "$")).isEqualTo(inTheList);
    }

    @Test
    void sends20LinksAtATime() throws Exception {
        makeAccountOlder(asha);

        var created = new ArrayList<String>();

        for (int i = 0; i < 41; i++) {
            created.addFirst(create(asha, "").toString());
        }

        var first = bodyOf(list(asha, null));
        var second = bodyOf(list(asha, JsonPath.read(first, "$.nextCursor")));
        var third = bodyOf(list(asha, JsonPath.read(second, "$.nextCursor")));

        assertThat(idsIn(first)).isEqualTo(created.subList(0, 20));
        assertThat(idsIn(second)).isEqualTo(created.subList(20, 40));
        assertThat(idsIn(third)).isEqualTo(created.subList(40, 41));
        assertThat(JsonPath.<String>read(third, "$.nextCursor")).isNull();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "goa-hotels",
                "GOA-Hotels.example/rooms",
                "https://goa-hotels.example",
                " rooms ",
                "day=2%20x",
                "a_b",
                "best-trip",
                "http://localhost:3000/s/asha/best-trip",
                "localhost:3000/s/best"
            })
    void findsALinkByItsAddressOrName(String search) throws Exception {
        chooseUsername(asha, "a");
        create(asha, "");
        var wanted = createFor(asha, "https://goa-hotels.example/Rooms?day=2%20x&t=a_b", "\"name\": \"best-trip\"");
        createFor(asha, "https://example.com/day=2020x-axb", "");
        createFor(ravi, "https://goa-hotels.example/Rooms?day=2%20x&t=a_b", "");

        assertThat(idsIn(bodyOf(search(asha, Map.of("search", search))))).containsExactly(wanted.toString());
    }

    /** For a bookmark: does its website have a link already? The address may look a little different there. */
    @ParameterizedTest
    @ValueSource(strings = {"https://goa-hotels.example/Rooms?day=2", "HTTPS://Goa-Hotels.example/Rooms?day=2"})
    void findsTheLinksToOneAddress(String address) throws Exception {
        var older = createFor(asha, "https://goa-hotels.example/Rooms?day=2", "");
        createFor(asha, "https://goa-hotels.example/Rooms", "");
        createFor(asha, "https://goa-hotels.example/Rooms?day=20", "");
        createFor(ravi, "https://goa-hotels.example/Rooms?day=2", "");
        var newer = createFor(asha, "https://goa-hotels.example/Rooms?day=2", "\"maxOpens\": 5");

        assertThat(idsIn(bodyOf(search(asha, Map.of("targetUrl", address)))))
                .containsExactly(newer.toString(), older.toString());
    }

    @Test
    void saysWhenAWebsiteCannotHaveALink() throws Exception {
        search(asha, Map.of("targetUrl", "http://localhost:3000/s/x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_LINK_TARGET"));
    }

    @Test
    void findsALinkByItsCode() throws Exception {
        create(asha, "");
        var wanted = create(asha, "");

        assertThat(idsIn(bodyOf(search(asha, Map.of("search", codeOf(wanted))))))
                .containsExactly(wanted.toString());
        assertThat(idsIn(bodyOf(search(ravi, Map.of("search", codeOf(wanted))))))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"nothing-like-this", "%", "example_com", "'; DROP TABLE short_links; --"})
    void aSearchCanFindNothing(String search) throws Exception {
        create(asha, "");

        search(asha, Map.of("search", search))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "\u0000"})
    void anEmptySearchShowsEverything(String search) throws Exception {
        create(asha, "");

        search(asha, Map.of("search", search))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void refusesASearchThatIsTooLong() throws Exception {
        search(asha, Map.of("search", "a".repeat(2049)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void showsOnlyLinksThatWorkOrOnlyTheOthers() throws Exception {
        var working = List.of(create(asha, ""), create(asha, "\"maxOpens\": 5"), create(asha, ""));
        update(working.getLast(), "expires_at = now() + interval '1 day'");

        var stopped = List.of(create(asha, ""), create(asha, ""), create(asha, ""), create(asha, ""));
        update(stopped.get(0), "turned_off_at = now()");
        update(stopped.get(1), "created_at = now() - interval '2 days', expires_at = now() - interval '1 day'");
        update(stopped.get(2), "max_opens = 3, open_count = 3");
        update(stopped.get(3), "blocked_at = now(), block_reason = 'SPAM'");

        assertThat(idsIn(bodyOf(search(asha, Map.of("working", "true"))))).isEqualTo(newestFirst(working));
        assertThat(idsIn(bodyOf(search(asha, Map.of("working", "false"))))).isEqualTo(newestFirst(stopped));
    }

    @Test
    void aSearchCanHaveMorePages() throws Exception {
        makeAccountOlder(asha);

        var wanted = new ArrayList<UUID>();

        for (int i = 0; i < 21; i++) {
            wanted.add(createFor(asha, "https://goa.example/" + i, ""));
            create(asha, "\"maxOpens\": 1");
        }

        var first = bodyOf(search(asha, Map.of("search", "goa.example", "working", "true")));
        var second = bodyOf(search(
                asha,
                Map.of("search", "goa.example", "working", "true", "cursor", JsonPath.read(first, "$.nextCursor"))));

        assertThat(idsIn(first)).isEqualTo(newestFirst(wanted).subList(0, 20));
        assertThat(idsIn(second)).isEqualTo(newestFirst(wanted).subList(20, 21));
        assertThat(JsonPath.<String>read(second, "$.nextCursor")).isNull();
    }

    @Test
    void theCursorOfAnotherUserShowsOnlyMyLinks() throws Exception {
        var mine = create(asha, "");
        var linkOfRavi = create(ravi, "");

        assertThat(idsIn(bodyOf(list(asha, linkOfRavi.toString())))).containsExactly(mine.toString());
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            ACTIVE,     max_opens = 5
            TURNED_OFF, turned_off_at = now()
            EXPIRED,    created_at = now() - interval '2 days'; expires_at = now() - interval '1 day'
            USED_UP,    max_opens = 3; open_count = 3
            BLOCKED,    blocked_at = now(); block_reason = 'SPAM'
            TURNED_OFF, turned_off_at = now(); max_opens = 1; open_count = 1
            BLOCKED,    blocked_at = now(); block_reason = 'SPAM'; turned_off_at = now()
            """)
    void saysIfTheLinkWorks(String expected, String columns) throws Exception {
        var link = create(asha, "");
        update(link, columns.replace(';', ','));

        show(asha, link).andExpect(jsonPath("$.status").value(expected));
        list(asha, null).andExpect(jsonPath("$.items[0].status").value(expected));
    }

    @Test
    void saysWhyVeryPlaceBlockedALink() throws Exception {
        var link = create(asha, "");
        sharing.block(link, BlockReason.PHISHING);

        show(asha, link).andExpect(jsonPath("$.blockReason").value("PHISHING"));
    }

    @Test
    void showsTheCurrentUsername() throws Exception {
        chooseUsername(asha, "a");
        create(asha, "\"name\": \"my-trip\"");
        var newUsername = chooseUsername(asha, "b");

        list(asha, null)
                .andExpect(
                        jsonPath("$.items[0].shortUrl").value("http://localhost:3000/s/" + newUsername + "/my-trip"));
    }

    // Change

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        chooseUsername(asha, "a");
        var link = create(
                asha,
                "\"name\": \"my-trip\", \"password\": \"goa2026\", \"maxOpens\": 10, \"expiresAt\": \"%s\""
                        .formatted(IN_7_DAYS));
        var before = JsonPath.<Object>read(bodyOf(show(asha, link)), "$");

        var after = bodyOf(change(asha, link, "{}").andExpect(status().isOk()));

        assertThat(JsonPath.<Object>read(after, "$")).isEqualTo(before);

        change(asha, link, "{\"maxOpens\": 20}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxOpens").value(20))
                .andExpect(jsonPath("$.name").value("my-trip"))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE))
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(jsonPath("$.expiresAt").value(IN_7_DAYS.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(openAs(link, "goa2026")).isEqualTo("opened");
    }

    @Test
    void nullRemovesARule() throws Exception {
        chooseUsername(asha, "a");
        var link = create(
                asha,
                "\"name\": \"my-trip\", \"password\": \"goa2026\", \"maxOpens\": 10, \"expiresAt\": \"%s\""
                        .formatted(IN_7_DAYS));

        change(asha, link, "{\"name\": null, \"password\": null, \"maxOpens\": null, \"expiresAt\": null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:3000/s/" + codeOf(link)))
                .andExpect(jsonPath("$.name").value(nullValue()))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.maxOpens").value(nullValue()))
                .andExpect(jsonPath("$.expiresAt").value(nullValue()));

        assertThat(openAs(link, null)).isEqualTo("opened");
    }

    @Test
    void theNewAddressOpensAtOnce() throws Exception {
        var link = create(asha, "");

        change(asha, link, "{\"targetUrl\": \" Example.com/new trip \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetUrl").value("https://example.com/new%20trip"));

        visit(codeOf(link)).andExpect(jsonPath("$.targetUrl").value("https://example.com/new%20trip"));
    }

    @Test
    void theNewNameWorksAndTheOldOneStops() throws Exception {
        var username = chooseUsername(asha, "a");
        var link = create(asha, "\"name\": \"my-trip\"");

        change(asha, link, "{\"name\": \" Goa-2026 \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:3000/s/" + username + "/goa-2026"));

        visit(username + "/goa-2026").andExpect(status().isOk());
        visit(username + "/my-trip").andExpect(status().isNotFound());
        visit(codeOf(link)).andExpect(status().isOk());

        // The old name is free for another link.
        create(asha, "\"name\": \"my-trip\"");
    }

    @Test
    void theSameNameAgainIsFine() throws Exception {
        chooseUsername(asha, "a");
        var link = create(asha, "\"name\": \"my-trip\"");

        change(asha, link, "{\"name\": \"my-trip\"}").andExpect(status().isOk());
    }

    @Test
    void refusesTheNameOfAnotherLink() throws Exception {
        chooseUsername(asha, "a");
        create(asha, "\"name\": \"my-trip\"");
        var link = create(asha, "\"name\": \"other\"");

        change(asha, link, "{\"name\": \"my-trip\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHARE_NAME_TAKEN"));

        show(asha, link).andExpect(jsonPath("$.name").value("other"));
    }

    @Test
    void onlyTheNewPasswordWorks(CapturedOutput output) throws Exception {
        var link = create(asha, "\"password\": \"goa2026\"");

        change(asha, link, "{\"password\": \"delhi2027\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(content().string(not(containsString("delhi2027"))));

        assertThat(openAs(link, "goa2026")).isEqualTo("WRONG_SHARE_PASSWORD");
        assertThat(openAs(link, "delhi2027")).isEqualTo("opened");
        assertThat(output).doesNotContain("delhi2027");
    }

    @Test
    void aHigherLimitOpensAUsedUpLinkAgain() throws Exception {
        var link = create(asha, "\"maxOpens\": 1");
        openAs(link, null);

        assertThat(openAs(link, null)).isEqualTo("SHARED_ITEM_USED_UP");

        change(asha, link, "{\"maxOpens\": 2}")
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.openCount").value(1));

        assertThat(openAs(link, null)).isEqualTo("opened");
        assertThat(openAs(link, null)).isEqualTo("SHARED_ITEM_USED_UP");
    }

    @Test
    void aNewEndDateOpensAnExpiredLinkAgain() throws Exception {
        var link = create(asha, "");
        update(link, "created_at = now() - interval '2 days', expires_at = now() - interval '1 day'");

        change(asha, link, "{\"expiresAt\": \"%s\"}".formatted(IN_7_DAYS))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.expiresAt").value(IN_7_DAYS.toString()));

        assertThat(openAs(link, null)).isEqualTo("opened");
    }

    @Test
    void turnsALinkOffAndOnAgain() throws Exception {
        var link = create(asha, "");

        change(asha, link, "{\"turnedOff\": true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TURNED_OFF"));
        visit(codeOf(link)).andExpect(status().isGone());

        change(asha, link, "{\"turnedOff\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        visit(codeOf(link)).andExpect(status().isOk());
    }

    @Test
    void turningOnDoesNotPromiseThatTheLinkWorks() throws Exception {
        var link = create(asha, "\"maxOpens\": 1");
        openAs(link, null);
        change(asha, link, "{\"turnedOff\": true}");

        change(asha, link, "{\"turnedOff\": false}")
                .andExpect(jsonPath("$.status").value("USED_UP"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            "targetUrl": "javascript:alert(1)"        | INVALID_LINK_TARGET
            "targetUrl": ""                           | INVALID_LINK_TARGET
            "targetUrl": "http://localhost:3000/s/x"  | INVALID_LINK_TARGET
            "expiresAt": "2020-01-01T00:00:00Z"       | INVALID_END_DATE
            "expiresAt": "tomorrow"                   | VALIDATION_FAILED
            "maxOpens": 0                             | INVALID_OPEN_LIMIT
            "maxOpens": "10"                          | VALIDATION_FAILED
            "password": "12345"                       | VALIDATION_FAILED
            "password": ""                            | VALIDATION_FAILED
            "name": "my trip"                         | VALIDATION_FAILED
            "name": ""                                | VALIDATION_FAILED
            """)
    void refusesAWrongValueAndChangesNothing(String wrong, String code) throws Exception {
        chooseUsername(asha, "a");
        var link = create(asha, "");
        var before = bodyOf(show(asha, link));

        var answer = change(asha, link, "{\"turnedOff\": true, %s}".formatted(wrong))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));

        if (code.equals("VALIDATION_FAILED")) {
            answer.andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].field").value(wrong.split("\"")[1]));
        }

        assertThat(bodyOf(show(asha, link))).isEqualTo(before);
    }

    @Test
    void oneUserCanChange300TimesInOneHour() throws Exception {
        var link = create(asha, "");
        var limit = new RateLimit("share-change", 300, Duration.ofHours(1));

        for (int i = 0; i < 300; i++) {
            rateLimiter.check(limit, asha.id().toString());
        }

        change(asha, link, "{\"maxOpens\": 5}").andExpect(status().isTooManyRequests());
        show(asha, link).andExpect(jsonPath("$.maxOpens").value(nullValue()));
    }

    // Delete

    @Test
    void deletesALinkForGood() throws Exception {
        var username = chooseUsername(asha, "a");
        var link = create(asha, "\"name\": \"my-trip\"");
        var code = codeOf(link);

        remove(asha, link).andExpect(status().isNoContent());

        list(asha, null).andExpect(jsonPath("$.items.length()").value(0));
        show(asha, link).andExpect(status().isNotFound());
        remove(asha, link).andExpect(status().isNotFound());
        visit(code).andExpect(status().isNotFound());
        visit(username + "/my-trip").andExpect(status().isNotFound());

        assertThat(jdbc.sql("SELECT count(*) FROM short_links WHERE shared_item_id = ?")
                        .param(link)
                        .query(Long.class)
                        .single())
                .isZero();

        // The name is free again.
        create(asha, "\"name\": \"my-trip\"");
    }

    // VeryPlace blocked it

    @Test
    void theOwnerCannotChangeOrDeleteABlockedLink() throws Exception {
        var link = create(asha, "");
        sharing.block(link, BlockReason.PHISHING);
        var before = bodyOf(show(asha, link));

        for (var body : List.of(
                "{\"turnedOff\": true}",
                "{\"turnedOff\": false}",
                "{\"targetUrl\": \"https://example.com/nice\"}",
                "{\"password\": \"goa2026\"}")) {
            assertLocked(change(asha, link, body));
        }

        assertLocked(remove(asha, link));
        assertThat(bodyOf(show(asha, link))).isEqualTo(before);
    }

    private static void assertLocked(ResultActions answer) throws Exception {
        answer.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"))
                .andExpect(
                        jsonPath("$.detail").value("VeryPlace blocked this link, so you cannot change or delete it."));
    }

    /** @param rules the inside of a JSON object, such as {@code "maxOpens": 10} */
    private UUID create(TestUser user, String rules) throws Exception {
        return createFor(user, WEBSITE, rules);
    }

    private UUID createFor(TestUser user, String targetUrl, String rules) throws Exception {
        var body = "{\"targetUrl\": \"%s\"%s}".formatted(targetUrl, rules.isEmpty() ? "" : ", " + rules);

        var answer = mvc.perform(post("/api/v1/links")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        return UUID.fromString(JsonPath.read(bodyOf(answer), "$.id"));
    }

    private ResultActions list(TestUser user, String cursor) throws Exception {
        var request = get("/api/v1/links").with(user);

        return mvc.perform(cursor == null ? request : request.param("cursor", cursor));
    }

    /** @param question such as "search" and "working" */
    private ResultActions search(TestUser user, Map<String, String> question) throws Exception {
        var request = get("/api/v1/links").with(user);
        question.forEach(request::param);

        return mvc.perform(request);
    }

    private ResultActions show(TestUser user, UUID link) throws Exception {
        return mvc.perform(get("/api/v1/links/{linkId}", link).with(user));
    }

    private ResultActions change(TestUser user, UUID link, String body) throws Exception {
        return mvc.perform(patch("/api/v1/links/{linkId}", link)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions remove(TestUser user, UUID link) throws Exception {
        return mvc.perform(delete("/api/v1/links/{linkId}", link).with(user));
    }

    /** Opens a link the way a visitor does, without a login. */
    private ResultActions visit(String path) throws Exception {
        return mvc.perform(get("/api/v1/shared-items/" + path));
    }

    /** Returns "opened", or the code of the error that the visitor gets. */
    private String openAs(UUID link, String password) throws Exception {
        var body = password == null ? "{}" : "{\"password\": \"%s\"}".formatted(password);
        var answer = bodyOf(mvc.perform(post("/api/v1/shared-items/{code}/opens", codeOf(link))
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)));

        return answer.contains("\"targetUrl\"") ? "opened" : JsonPath.read(answer, "$.code");
    }

    private String chooseUsername(TestUser user, String start) throws Exception {
        var username = start + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mvc.perform(patch("/api/v1/accounts/me/username")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\"}".formatted(username)))
                .andExpect(status().isOk());

        return username;
    }

    private String codeOf(UUID link) {
        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?")
                .param(link)
                .query(String.class)
                .single();
    }

    private void update(UUID link, String columns) {
        jdbc.sql("UPDATE shared_items SET %s WHERE id = ?".formatted(columns))
                .param(link)
                .update();
    }

    /** New accounts can share only 20 things. */
    private void makeAccountOlder(TestUser user) {
        jdbc.sql("UPDATE accounts SET created_at = now() - interval '2 days' WHERE id = ?")
                .param(user.id())
                .update();
    }

    private static List<String> newestFirst(List<UUID> links) {
        return links.reversed().stream().map(UUID::toString).toList();
    }

    private static List<String> idsIn(String list) {
        return JsonPath.read(list, "$.items[*].id");
    }

    private static String bodyOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
