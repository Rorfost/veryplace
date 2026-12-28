package com.veryplace.sharing.internal.guests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.common.Sha256;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.access.GuestItems;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest(properties = "veryplace.guest-sharing.enabled=true")
@AutoConfigureMockMvc
class GuestControllerTests {

    private static final String WEBSITE = "https://example.com/goa?day=2";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    GuestItems guestItems;

    @Autowired
    SharingService sharing;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    // Create

    @Test
    void saysThatGuestsCanShare() throws Exception {
        mvc.perform(get("/api/v1/guest-sharing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void aGuestGetsALinkFor30DaysAndTheOnlyKey() throws Exception {
        var item = createLink(Map.of());

        assertThat(item.shortUrl()).matches("https?://.+/s/[2-9a-z]{8}");
        assertThat(item.expiresAt()).isCloseTo(Instant.now().plus(30, ChronoUnit.DAYS), within(1, ChronoUnit.MINUTES));
        assertThat(item.key()).hasSize(43);

        var saved = jdbc.sql("SELECT account_id, guest_key_hash FROM shared_items WHERE id = ?")
                .param(item.id())
                .query()
                .singleRow();

        assertThat(saved.get("account_id")).isNull();
        assertThat((byte[]) saved.get("guest_key_hash")).isEqualTo(Sha256.hash(item.key()));
    }

    @Test
    void aGuestCanShareAText() throws Exception {
        var item = createItem("/guest-texts", Map.of("title", "Goa", "content", "Bring a hat", "format", "CODE"));

        look(item.end())
                .andExpect(jsonPath("$.kind").value("TEXT"))
                .andExpect(jsonPath("$.website").value(nullValue()));
        open(item.end())
                .andExpect(jsonPath("$.text.title").value("Goa"))
                .andExpect(jsonPath("$.text.content").value("Bring a hat"))
                .andExpect(jsonPath("$.text.format").value("CODE"));
    }

    @Test
    void aTextOfAGuestIsShorter() throws Exception {
        create("/guest-texts", Map.of("content", "a".repeat(10_000))).andExpect(status().isCreated());

        create("/guest-texts", Map.of("content", "a".repeat(10_001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("content"));
    }

    @Test
    void theAddressOfAWebsiteIsCheckedAsStrictlyAsWithAnAccount() throws Exception {
        create("/guest-links", Map.of("targetUrl", "http://192.168.1.1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_LINK_TARGET"));
    }

    static Stream<Map<String, Object>> extras() {
        return Stream.of(
                Map.of("password", "goa2026!"),
                Map.of("maxOpens", 5),
                Map.of("expiresAt", Instant.now().plus(1, ChronoUnit.DAYS).toString()));
    }

    @ParameterizedTest
    @MethodSource("extras")
    void aGuestNeverGetsALinkThatOnlyLooksProtected(Map<String, Object> extra) throws Exception {
        for (var address : List.of("/guest-links", "/guest-texts")) {
            var body = new HashMap<>(extra);
            body.put("targetUrl", WEBSITE);
            body.put("content", "Hello");

            create(address, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].field")
                            .value(extra.keySet().iterator().next()))
                    .andExpect(jsonPath("$.errors[0].message").value("needs an account"));
        }
    }

    @Test
    void oneNetworkCanShare20ThingsInOneHour() throws Exception {
        var network = AccountTestConfiguration.newAddress();

        for (int count = 0; count < 20; count++) {
            createFrom(network).andExpect(status().isCreated());
        }

        createFrom(network)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("GUEST_LIMIT"));
        createFrom(AccountTestConfiguration.newAddress()).andExpect(status().isCreated());
    }

    // Names

    @Test
    void aNameIsOnlyForOneGuest() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name.toUpperCase()));

        assertThat(item.shortUrl()).endsWith("/s/" + name);

        create("/guest-links", Map.of("targetUrl", WEBSITE, "name", name)).andExpect(isTaken());
        create("/guest-texts", Map.of("content", "Hello", "name", name)).andExpect(isTaken());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"login", "log-in", "Ad_Min", "veryplace-help", "very-place", "bcdfghjk", "2345678923456789"})
    void aNameCannotLookLikeOursOrLikeACode(String name) throws Exception {
        create("/guest-links", Map.of("targetUrl", WEBSITE, "name", name)).andExpect(isTaken());
    }

    @Test
    void aNameCannotBeAUsername() throws Exception {
        var user = users.createAndLogIn();
        var username = giveUsername(user, null);
        var oldUsername = giveUsername(user, "now() - interval '90 days'");

        create("/guest-links", Map.of("targetUrl", WEBSITE, "name", username)).andExpect(isTaken());
        create("/guest-links", Map.of("targetUrl", WEBSITE, "name", oldUsername))
                .andExpect(isTaken());
    }

    @Test
    void aUserCanHaveTheSameNameUnderTheUsername() throws Exception {
        var name = newName();
        createLink(Map.of("name", name));

        var asha = users.createAndLogIn();
        var username = giveUsername(asha, null);

        mvc.perform(post("/api/v1/links")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("targetUrl", WEBSITE, "name", name))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value(endsWith("/s/" + username + "/" + name)));
    }

    @Test
    void onlyOneOfTwoGuestsGetsANameAtTheSameMoment() throws Exception {
        var name = newName();

        var answers = IntStream.range(0, 6)
                .parallel()
                .mapToObj(_ -> {
                    try {
                        return create("/guest-links", Map.of("targetUrl", WEBSITE, "name", name))
                                .andReturn()
                                .getResponse()
                                .getStatus();
                    } catch (Exception exception) {
                        throw new IllegalStateException(exception);
                    }
                })
                .toList();

        assertThat(answers).containsOnlyOnce(201).containsOnly(201, 409);
    }

    // Visitors

    @Test
    void aVisitorSeesWhereALinkGoesBeforeItOpens() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name));

        for (var link : List.of(name, name.toUpperCase())) {
            look(link)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.website").value("example.com"))
                    .andExpect(jsonPath("$.targetUrl").value(nullValue()));
        }

        assertThat(openCountOf(item)).isZero();

        open(name).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        assertThat(openCountOf(item)).isOne();
    }

    @ParameterizedTest
    @CsvSource({
        "https://www.example.com:8443/a?b=1, example.com:8443",
        "http://sites.example.com#a, sites.example.com",
        "https://पर्यटन.example, xn--c2bseue8o.example",
    })
    void showsOnlyTheDomainOfTheWebsite(String targetUrl, String website) throws Exception {
        var item = createLink(Map.of("targetUrl", targetUrl));

        look(item.end()).andExpect(jsonPath("$.website").value(website));
    }

    // Delete

    @Test
    void theKeyDeletesTheItemAndTheNameIsFreeAgain() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name));

        deleteItem(item.id(), "wrong-key").andExpect(isUnknown());
        look(name).andExpect(status().isOk());

        deleteItem(item.id(), item.key()).andExpect(status().isNoContent());
        look(name).andExpect(isUnknown());
        deleteItem(item.id(), item.key()).andExpect(isUnknown());

        createLink(Map.of("name", name));
    }

    @Test
    void aGuestCannotRemoveWhatWeBlocked() throws Exception {
        var item = createLink(Map.of());
        sharing.block(item.id(), BlockReason.PHISHING);

        deleteItem(item.id(), item.key())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"));
    }

    // Keep

    @Test
    void afterTheLoginTheItemsBelongToTheAccount() throws Exception {
        var name = newName();
        var link = createLink(Map.of("name", name));
        var text = createItem("/guest-texts", Map.of("content", "Hello"));
        var asha = users.createAndLogIn();

        keep(asha, link, text)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keptIds.length()").value(2));

        // The link is the same, and it has no end.
        mvc.perform(get("/api/v1/links").param("search", name).with(asha))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].shortUrl").value(link.shortUrl()))
                .andExpect(jsonPath("$.items[0].expiresAt").value(nullValue()))
                .andExpect(jsonPath("$.items[0].status").value("ACTIVE"));

        mvc.perform(get("/api/v1/texts/" + text.id()).with(asha)).andExpect(status().isOk());

        // We know now who shared it, so it opens at once.
        look(name).andExpect(jsonPath("$.targetUrl").value(WEBSITE));

        // The old key is worth nothing.
        deleteItem(link.id(), link.key()).andExpect(isUnknown());
        keep(users.createAndLogIn(), link).andExpect(jsonPath("$.keptIds").isEmpty());
    }

    @Test
    void aNameFromTheAccountDoesNotBreakTheOldLink() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name));
        var asha = users.createAndLogIn();
        var username = giveUsername(asha, null);
        keep(asha, item);

        mvc.perform(patch("/api/v1/links/" + item.id())
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"goa\"}"))
                .andExpect(jsonPath("$.shortUrl").value(endsWith("/s/" + username + "/goa")));

        look(name).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        look(username + "/goa").andExpect(jsonPath("$.targetUrl").value(WEBSITE));
    }

    @Test
    void oneOldItemDoesNotStopTheOthers() throws Exception {
        var item = createLink(Map.of());
        var deleted = createLink(Map.of());
        deleteItem(deleted.id(), deleted.key());

        keep(users.createAndLogIn(), deleted, new Item(item.id(), "wrong-key", "", null), item)
                .andExpect(jsonPath("$.keptIds.length()").value(1))
                .andExpect(jsonPath("$.keptIds[0]").value(item.id().toString()));
    }

    // The end

    @Test
    void anItemStopsAfterItsEndButItsNameIsStillTaken() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name));
        endAgo(item, 29);
        guestItems.deleteOld();

        look(name).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_EXPIRED"));
        create("/guest-links", Map.of("targetUrl", WEBSITE, "name", name)).andExpect(isTaken());

        // It is not too late to keep it.
        keep(users.createAndLogIn(), item)
                .andExpect(jsonPath("$.keptIds.length()").value(1));
        look(name).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
    }

    @Test
    void anItemIsDeleted30DaysAfterItsEnd() throws Exception {
        var name = newName();
        var item = createLink(Map.of("name", name));
        endAgo(item, 31);

        guestItems.deleteOld();

        look(name).andExpect(isUnknown());
        assertThat(jdbc.sql("SELECT count(*) FROM short_links WHERE shared_item_id = ?")
                        .param(item.id())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void theJobNeverTouchesTheItemsOfAccounts() throws Exception {
        var item = createLink(Map.of());
        keep(users.createAndLogIn(), item);
        endAgo(item, 400);

        guestItems.deleteOld();

        look(item.end()).andExpect(jsonPath("$.code").value("SHARED_ITEM_EXPIRED"));
    }

    private record Item(UUID id, String key, String shortUrl, Instant expiresAt) {

        /** The part after "/s/". */
        String end() {
            return shortUrl.substring(shortUrl.indexOf("/s/") + 3);
        }
    }

    private static String newName() {
        // The letter "a" is in no code.
        return "a-" + UUID.randomUUID();
    }

    private static ResultMatcher isTaken() {
        return result -> {
            status().isConflict().match(result);
            jsonPath("$.code").value("GUEST_NAME_TAKEN").match(result);
        };
    }

    private static ResultMatcher isUnknown() {
        return result -> {
            status().isNotFound().match(result);
            jsonPath("$.code").value("SHARED_ITEM_NOT_FOUND").match(result);
        };
    }

    private Item createLink(Map<String, Object> fields) throws Exception {
        var body = new HashMap<String, Object>(Map.of("targetUrl", WEBSITE));
        body.putAll(fields);

        return createItem("/guest-links", body);
    }

    private Item createItem(String address, Map<String, Object> body) throws Exception {
        var answer = create(address, body)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new Item(
                UUID.fromString(JsonPath.read(answer, "$.id")),
                JsonPath.read(answer, "$.key"),
                JsonPath.read(answer, "$.shortUrl"),
                Instant.parse(JsonPath.read(answer, "$.expiresAt")));
    }

    private ResultActions create(String address, Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/v1" + address)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions createFrom(String network) throws Exception {
        return mvc.perform(post("/api/v1/guest-links")
                .with(csrf().asHeader())
                .with(request -> {
                    request.setRemoteAddr(network);

                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetUrl\": \"example.com\"}"));
    }

    private ResultActions deleteItem(UUID id, String key) throws Exception {
        return mvc.perform(
                delete("/api/v1/guest-items/" + id).with(csrf().asHeader()).header("X-Item-Key", key));
    }

    private ResultActions keep(TestUser user, Item... items) throws Exception {
        var body = Map.of(
                "items",
                Stream.of(items)
                        .map(item -> Map.of("id", item.id(), "key", item.key()))
                        .toList());

        return mvc.perform(post("/api/v1/accounts/me/guest-items")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions look(String end) throws Exception {
        return mvc.perform(get("/api/v1/shared-items/" + end).header("User-Agent", "Mozilla/5.0 Chrome/140"));
    }

    private ResultActions open(String end) throws Exception {
        return mvc.perform(post("/api/v1/shared-items/" + end + "/opens")
                .with(csrf().asHeader())
                .header("User-Agent", "Mozilla/5.0 Chrome/140")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private void endAgo(Item item, int days) {
        jdbc.sql("""
                        UPDATE shared_items
                        SET created_at = now() - interval '900 days', expires_at = now() - make_interval(days => ?)
                        WHERE id = ?
                        """).params(days, item.id()).update();
    }

    private long openCountOf(Item item) {
        return jdbc.sql("SELECT open_count FROM shared_items WHERE id = ?")
                .param(item.id())
                .query(Long.class)
                .single();
    }

    /** @param replacedAt a time in SQL for an old username */
    private String giveUsername(TestUser user, String replacedAt) {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        jdbc.sql("INSERT INTO usernames (username, account_id, replaced_at) VALUES (?, ?, %s)".formatted(replacedAt))
                .params(username, user.id())
                .update();

        return username;
    }
}
