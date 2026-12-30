package com.veryplace.profiles.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.common.TestPictures;
import java.awt.Color;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** The profile from the first change until a visitor sees it. */
@AppTest
class ProfileControllerTests {

    private static final String MINE = "/api/v1/my-profile";

    private final String username =
            "raj_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    JdbcClient jdbc;

    TestUser raj;

    @BeforeEach
    void createUser() throws Exception {
        raj = users.createAndLogIn();
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, raj.id())
                .update();
    }

    // The page

    @Test
    void aProfileIsOffUntilTheUserTurnsItOn() throws Exception {
        change("{\"about\": \"I build small tools.\"}")
                .andExpect(jsonPath("$.isOn").value(false));
        String answerWhenOff = textOf(visit(username).andExpect(status().isNotFound()));
        String answerForNobody = textOf(visit("nobody_" + username.substring(4)).andExpect(status().isNotFound()));

        assertThat(answerWhenOff.replace(username, "x"))
                .isEqualTo(answerForNobody.replace("nobody_" + username.substring(4), "x"));

        change("{\"isOn\": true}").andExpect(jsonPath("$.about").value("I build small tools."));
        visit(username)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.name").value("Test user"))
                .andExpect(jsonPath("$.about").value("I build small tools."))
                // Nothing that the user did not put there.
                .andExpect(content().string(not(containsString(raj.email()))))
                .andExpect(content().string(not(containsString(raj.id().toString()))));

        change("{\"isOn\": false}");
        visit(username).andExpect(status().isNotFound());
    }

    @Test
    void anOldUsernameLeadsToTheNewOne() throws Exception {
        change("{\"isOn\": true}");
        jdbc.sql("UPDATE usernames SET replaced_at = now() WHERE username = ?")
                .param(username)
                .update();
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params("new_" + username, raj.id())
                .update();

        visit(username).andExpect(jsonPath("$.username").value("new_" + username));
    }

    @Test
    void nobodySeesTheProfileOfABlockedAccount() throws Exception {
        change("{\"isOn\": true}");
        jdbc.sql("UPDATE accounts SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?")
                .param(raj.id())
                .update();

        visit(username).andExpect(status().isNotFound());
    }

    @Test
    void nobodyCanLookLikeOurTeam() throws Exception {
        change("{\"isOn\": true}");
        jdbc.sql("UPDATE accounts SET name = 'Very-Place Support' WHERE id = ?")
                .param(raj.id())
                .update();

        visit(username).andExpect(jsonPath("$.name").value(username));
    }

    @Test
    void showsThePhotoOnlyWhenTheUserWantsIt() throws Exception {
        change("{\"isOn\": true}");
        byte[] picture = TestPictures.draw("png", 64, 64, Color.BLUE);
        mvc.perform(multipart("/api/v1/accounts/me/photo")
                        .file(new MockMultipartFile("file", "me.png", "image/png", picture))
                        .with(raj))
                .andExpect(status().is2xxSuccessful());
        String photo = JsonPath.read(textOf(visit(username)), "$.photoUrl");

        mvc.perform(get(photo).with(visitor()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        change("{\"showsPhoto\": false}");
        visit(username).andExpect(jsonPath("$.photoUrl", nullValue()));
        mvc.perform(get(photo).with(visitor())).andExpect(status().isNotFound());
    }

    // The links

    @Test
    void savesWebsitesAndEmailAddresses() throws Exception {
        change("{\"isOn\": true}");
        changeLinks("""
                {"links": [{"url": "github.com/raj", "label": "My code"}, {"url": "raj@example.com"}]}
                """).andExpect(status().isOk());

        visit(username)
                .andExpect(jsonPath("$.links[*].url", contains("https://github.com/raj", "mailto:raj@example.com")))
                .andExpect(jsonPath("$.links[0].label").value("My code"))
                .andExpect(jsonPath("$.links[1].label", nullValue()));

        changeLinks("{\"links\": []}").andExpect(jsonPath("$.links", empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "mailto:raj@example.com?bcc=all@example.com", "no website"})
    void refusesALinkThatCouldHurtAVisitor(String url) throws Exception {
        changeLinks("{\"links\": [{\"url\": \"%s\"}]}".formatted(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROFILE_LINK"));
    }

    // The things

    @Test
    void showsACollectionAndASingleNote() throws Exception {
        change("{\"isOn\": true}");
        String trip = collections.create(raj, "Trip to Goa");
        collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String note = collections.createThing(raj, ThingKind.NOTE, "My story");
        share("collections", trip);
        share("notes", note);

        show("COLLECTION", trip).andExpect(status().isNoContent());
        show("NOTE", note).andExpect(status().isNoContent());
        // A second time changes nothing.
        show("NOTE", note).andExpect(status().isNoContent());

        visit(username)
                .andExpect(jsonPath("$.things[*].name", contains("Trip to Goa", "My story")))
                .andExpect(jsonPath("$.things[0].things").value(1))
                .andExpect(jsonPath("$.things[0].path", containsString("/s/")));

        send(put(MINE + "/things"), "{\"thingIds\": [\"%s\"]}".formatted(note)).andExpect(status().isNoContent());
        visit(username).andExpect(jsonPath("$.things[*].name", contains("My story", "Trip to Goa")));

        mvc.perform(delete(MINE + "/things/NOTE/" + note).with(raj)).andExpect(status().isNoContent());
        visit(username).andExpect(jsonPath("$.things", hasSize(1)));
    }

    @Test
    void onlyThingsWithAnOpenLinkFitOnTheProfile() throws Exception {
        String trip = collections.create(raj, "Trip to Goa");
        show("COLLECTION", trip)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_THING_NOT_FOUND"));

        send(post("/api/v1/collections/" + trip + "/share"), "{\"password\": \"goa2026\"}");
        show("COLLECTION", trip)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROFILE_THING_CLOSED"));
    }

    @Test
    void hidesAThingAsLongAsItsLinkIsProtected() throws Exception {
        change("{\"isOn\": true}");
        String trip = collections.create(raj, "Trip to Goa");
        share("collections", trip);
        show("COLLECTION", trip);

        String link = "/api/v1/collections/" + trip + "/share";
        send(patch(link), "{\"password\": \"goa2026\"}").andExpect(status().isOk());
        visit(username).andExpect(jsonPath("$.things", empty()));
        mvc.perform(get(MINE).with(raj))
                .andExpect(jsonPath("$.things[0].whyHidden").value("PROTECTED"));

        send(patch(link), "{\"password\": null}").andExpect(status().isOk());
        visit(username).andExpect(jsonPath("$.things", hasSize(1)));
    }

    @Test
    void aNewLinkDoesNotBringAThingBack() throws Exception {
        change("{\"isOn\": true}");
        String trip = collections.create(raj, "Trip to Goa");
        share("collections", trip);
        show("COLLECTION", trip);

        mvc.perform(delete("/api/v1/collections/" + trip + "/share").with(raj)).andExpect(status().isNoContent());
        share("collections", trip);

        visit(username).andExpect(jsonPath("$.things", empty()));
        mvc.perform(get(MINE).with(raj)).andExpect(jsonPath("$.things", empty()));
    }

    @Test
    void aThingInTheTrashIsNotOnTheProfile() throws Exception {
        change("{\"isOn\": true}");
        String note = collections.createThing(raj, ThingKind.NOTE, "My story");
        share("notes", note);
        show("NOTE", note);

        mvc.perform(delete("/api/v1/notes/" + note).with(raj)).andExpect(status().is2xxSuccessful());

        visit(username).andExpect(jsonPath("$.things", empty()));
    }

    // The QR code

    @Test
    void theQrCodeNeedsAUsername() throws Exception {
        mvc.perform(get(MINE + "/qr-code").with(raj))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
        mvc.perform(get(MINE + "/qr-code").with(users.createAndLogIn())).andExpect(status().isNotFound());
    }

    private ResultActions change(String body) throws Exception {
        return send(patch(MINE), body).andExpect(status().isOk());
    }

    private ResultActions changeLinks(String body) throws Exception {
        return send(put(MINE + "/links"), body);
    }

    private void share(String feature, String id) throws Exception {
        send(post("/api/v1/%s/%s/share".formatted(feature, id)), "{}").andExpect(status().isCreated());
    }

    private ResultActions show(String kind, String id) throws Exception {
        return send(put(MINE + "/things/" + kind + "/" + id), "");
    }

    private ResultActions visit(String name) throws Exception {
        return mvc.perform(get("/api/v1/profiles/" + name).with(visitor()));
    }

    private RequestPostProcessor visitor() {
        return request -> {
            request.setRemoteAddr(visitor);

            return request;
        };
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(raj).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
