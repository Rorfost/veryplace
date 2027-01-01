package com.veryplace.community.internal.service;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.access.PersonBlocked;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Publish a collection, find it, follow its author, say thank you, and make all of this stop. */
@AppTest
class CommunityTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    ApplicationEventPublisher events;

    TestUser asha;
    TestUser ravi;
    String username;
    String guide;
    String visitKey;

    /** Only the collections of this test have it. */
    String word;

    @BeforeEach
    void ashaHasAGuideWithALink() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        username = "a" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        word = "w" + UUID.randomUUID().toString().substring(0, 8);
        guide = collections.create(asha, word + " guide");
        collections.addNew(asha, guide, ThingKind.NOTE, "First steps");
        visitKey = collections.visit(asha, guide);
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, asha.id())
                .update();
    }

    @Test
    void aLinkAloneNeverMakesACollectionPublic() throws Exception {
        search(word).andExpect(jsonPath("$.collections", empty()));

        publish().andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CANNOT_PUBLISH_YET"));
        turnProfile(true);
        search(word).andExpect(jsonPath("$.collections", empty()));

        publish()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPublished").value(true))
                .andExpect(jsonPath("$.missing", empty()));
        search(word)
                .andExpect(jsonPath("$.collections[*].name", contains(word + " guide")))
                .andExpect(jsonPath("$.collections[0].author.username").value(username))
                .andExpect(jsonPath("$.collections[0].things").value(1))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void everythingThatClosesTheCollectionHidesItAtOnce() throws Exception {
        turnProfile(true);
        publish().andExpect(status().isOk());
        search("@" + username).andExpect(jsonPath("$.collections[*].id", contains(guide)));

        change("/share", "{\"password\": \"open sesame\"}");
        search(word).andExpect(jsonPath("$.collections", empty()));
        mvc.perform(get(publication()).with(asha))
                .andExpect(jsonPath("$.isPublished").value(true))
                .andExpect(jsonPath("$.missing", contains("LINK")));

        change("/share", "{\"password\": null}");
        search(word).andExpect(jsonPath("$.collections[*].id", contains(guide)));

        turnProfile(false);
        search(word).andExpect(jsonPath("$.collections", empty()));
        mvc.perform(get("/api/v1/public-collections").param("author", username)).andExpect(status().isNotFound());

        turnProfile(true);
        mvc.perform(get("/api/v1/public-collections").param("author", username))
                .andExpect(jsonPath("$.collections[*].id", contains(guide)));
        mvc.perform(delete(publication()).with(asha)).andExpect(status().isOk());
        search(word).andExpect(jsonPath("$.collections", empty()));
    }

    @Test
    void everyPersonCountsOneTimeForThanksAndSaves() throws Exception {
        thank(ravi).andExpect(status().isNotFound());
        turnProfile(true);
        publish().andExpect(status().isOk());

        thank(ravi).andExpect(status().isNoContent());
        thank(ravi).andExpect(status().isNoContent());
        // The own one does not count.
        thank(asha).andExpect(status().isNoContent());
        save(ravi);
        save(ravi);

        openCommunity(ravi)
                .andExpect(jsonPath("$.collection.thanks").value(1))
                .andExpect(jsonPath("$.collection.saves").value(1))
                .andExpect(jsonPath("$.collection.isThanked").value(true));
        openCommunity(asha)
                .andExpect(jsonPath("$.collection.isMine").value(true))
                .andExpect(jsonPath("$.collection.isThanked").value(false));
        mvc.perform(get("/api/v1/public-collections").param("order", "POPULAR"))
                .andExpect(jsonPath("$.collections[*].id", hasItem(guide)));

        mvc.perform(delete("/api/v1/public-collections/" + guide + "/thanks").with(ravi))
                .andExpect(status().isNoContent());
        openCommunity(ravi).andExpect(jsonPath("$.collection.thanks").value(0));
    }

    @Test
    void followersSeeNewCollectionsAndOnlyTheAuthorSeesWhoTheyAre() throws Exception {
        follow(ravi).andExpect(status().isNotFound());
        turnProfile(true);
        publish().andExpect(status().isOk());
        showFeed(ravi).andExpect(jsonPath("$.collections", empty()));

        follow(ravi).andExpect(status().isNoContent());
        follow(asha).andExpect(status().isNoContent());

        showFeed(ravi).andExpect(jsonPath("$.collections[*].id", contains(guide)));
        showNumbers(ravi)
                .andExpect(jsonPath("$.collections").value(1))
                .andExpect(jsonPath("$.followers").value(1))
                .andExpect(jsonPath("$.isFollowed").value(true));
        mvc.perform(get("/api/v1/followed-people").with(ravi))
                .andExpect(jsonPath("$.people[*].username", contains(username)))
                .andExpect(jsonPath("$.people[0].hasProfile").value(true));

        String followers = mvc.perform(get("/api/v1/my-followers").with(asha))
                .andExpect(jsonPath("$.people[*].name", contains("Test user")))
                .andExpect(jsonPath("$.people[0].hasProfile").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        mvc.perform(delete("/api/v1/my-followers/" + JsonPath.<String>read(followers, "$.people[0].id"))
                        .with(asha))
                .andExpect(status().isNoContent());
        showFeed(ravi).andExpect(jsonPath("$.collections", empty()));
    }

    @Test
    void aBlockedPersonCannotFollow() throws Exception {
        turnProfile(true);
        follow(ravi).andExpect(status().isNoContent());

        jdbc.sql("INSERT INTO access_blocks (account_id, blocked_id) VALUES (?, ?)")
                .params(asha.id(), ravi.id())
                .update();
        events.publishEvent(new PersonBlocked(asha.id(), ravi.id()));

        showNumbers(ravi).andExpect(jsonPath("$.followers").value(0));
        follow(ravi)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FOLLOWING_NOT_POSSIBLE"));
    }

    private void turnProfile(boolean isOn) {
        jdbc.sql("""
                        INSERT INTO profiles (account_id, is_on) VALUES (:id, :isOn)
                        ON CONFLICT (account_id) DO UPDATE SET is_on = :isOn
                        """).param("id", asha.id()).param("isOn", isOn).update();
    }

    private String publication() {
        return "/api/v1/collections/" + guide + "/publication";
    }

    private ResultActions publish() throws Exception {
        return mvc.perform(put(publication()).with(asha));
    }

    private void change(String below, String body) throws Exception {
        mvc.perform(patch("/api/v1/collections/" + guide + below)
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    /** Without a login. */
    private ResultActions search(String words) throws Exception {
        return mvc.perform(get("/api/v1/public-collections").param("search", words))
                .andExpect(status().isOk());
    }

    private ResultActions thank(TestUser user) throws Exception {
        return mvc.perform(
                put("/api/v1/public-collections/" + guide + "/thanks").with(user));
    }

    private ResultActions follow(TestUser user) throws Exception {
        return mvc.perform(put("/api/v1/profiles/" + username + "/follow").with(user));
    }

    private ResultActions showFeed(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/followed-collections").with(user)).andExpect(status().isOk());
    }

    private ResultActions showNumbers(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/profiles/" + username + "/community").with(user))
                .andExpect(status().isOk());
    }

    private ResultActions openCommunity(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/shared-collection/community").with(user).header("X-Visit-Key", visitKey))
                .andExpect(status().isOk());
    }

    private void save(TestUser user) throws Exception {
        mvc.perform(post("/api/v1/saved-copies/from-link")
                        .with(user)
                        .header("X-Visit-Key", visitKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().is2xxSuccessful());
    }
}
