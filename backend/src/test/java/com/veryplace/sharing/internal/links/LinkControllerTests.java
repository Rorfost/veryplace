package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class LinkControllerTests {

    private static final String WEBSITE = "https://example.com/goa-trip?day=2";

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @MockitoSpyBean
    ShortLinkRepository links;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    @Test
    void createsALinkForTheUserWhoIsLoggedIn() throws Exception {
        create(asha, WEBSITE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.shortUrl").value(matchesPattern("http://localhost:3000/s/[2-9b-z]{8}")))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE))
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(".+Z")));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link)
                        .containsEntry("kind", "LINK")
                        .containsEntry("target_url", WEBSITE)
                        .containsEntry("expires_at", null)
                        .containsEntry("password_hash", null)
                        .containsEntry("max_opens", null));

        assertThat(linksOf(ravi)).isEmpty();
    }

    @Test
    void theShortAddressEndsWithTheSavedCode() throws Exception {
        create(asha, WEBSITE)
                .andExpect(jsonPath("$.shortUrl")
                        .value("http://localhost:3000/s/"
                                + linksOf(asha).getFirst().get("code")));
    }

    @Test
    void savesTheCleanedAddress() throws Exception {
        create(asha, "\u00a0 Example.com/my trip ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetUrl").value("https://example.com/my%20trip"));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link).containsEntry("target_url", "https://example.com/my%20trip"));
    }

    @Test
    void theSameAddressTwiceGivesTwoLinks() throws Exception {
        create(asha, WEBSITE).andExpect(status().isCreated());
        create(asha, WEBSITE).andExpect(status().isCreated());

        assertThat(linksOf(asha))
                .extracting(link -> link.get("code"))
                .hasSize(2)
                .doesNotHaveDuplicates();
    }

    @Test
    void createsALinkWithAnOwnName() throws Exception {
        var username = chooseUsername(asha);

        create(asha, WEBSITE, " My-Trip\u00a0")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:3000/s/" + username + "/my-trip"));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link).containsEntry("name", "my-trip"));
    }

    @Test
    void refusesANameThatTheUserAlreadyUses() throws Exception {
        chooseUsername(asha);
        create(asha, WEBSITE, "my-trip").andExpect(status().isCreated());

        create(asha, "https://example.com/other", "MY-TRIP")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHARE_NAME_TAKEN"))
                .andExpect(jsonPath("$.detail").value("You already use this name. Choose another one."));

        assertThat(linksOf(asha)).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-trip", "trip-", "my trip", "my/trip", "..", "यात्रा", "trip\n1", "%20"})
    void refusesAWrongName(String name) throws Exception {
        assertRefused(create(asha, WEBSITE, name), "VALIDATION_FAILED")
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void aNameNeedsAUsername() throws Exception {
        create(asha, WEBSITE, "my-trip")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USERNAME_NEEDED"));

        assertThat(linksOf(asha)).isEmpty();
    }

    @Test
    void refusesAnAddressThatIsNotAWebsite() throws Exception {
        assertRefused(create(asha, "javascript:alert(1)"), "INVALID_LINK_TARGET");
        assertRefused(create(asha, "https://example.com/" + "a".repeat(2048)), "LINK_TARGET_TOO_LONG");

        assertThat(linksOf(asha)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"targetUrl\": null}", "{\"targetUrl\": \" \"}"})
    void needsAnAddress(String body) throws Exception {
        assertRefused(send(asha, body), "VALIDATION_FAILED");
    }

    @Test
    void savesNothingWhenHalfOfItFails() throws Exception {
        doThrow(new IllegalStateException("Expected by the test")).when(links).save(any());

        create(asha, WEBSITE).andExpect(status().isInternalServerError());

        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                        .param(asha.id())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void oneUserCanCreate100LinksInOneHour() throws Exception {
        for (int i = 0; i < 100; i++) {
            create(asha, WEBSITE).andExpect(status().isCreated());
        }

        create(asha, WEBSITE).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        assertThat(linksOf(asha)).hasSize(100);

        create(ravi, WEBSITE).andExpect(status().isCreated());
    }

    private static ResultActions assertRefused(ResultActions answer, String code) throws Exception {
        return answer.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));
    }

    private String chooseUsername(TestUser user) throws Exception {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mvc.perform(patch("/api/v1/accounts/me/username")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username))))
                .andExpect(status().isOk());

        return username;
    }

    private ResultActions create(TestUser user, String targetUrl) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", targetUrl)));
    }

    private ResultActions create(TestUser user, String targetUrl, String name) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", targetUrl, "name", name)));
    }

    private ResultActions send(TestUser user, String body) throws Exception {
        return mvc.perform(post("/api/v1/links")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private List<Map<String, Object>> linksOf(TestUser user) {
        return jdbc.sql("""
                        SELECT * FROM shared_items JOIN short_links ON shared_item_id = id
                        WHERE account_id = ?
                        """).param(user.id()).query().listOfRows();
    }
}
