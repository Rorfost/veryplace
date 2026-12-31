package com.veryplace.collections.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Several links to the same thing. */
@AppTest
class ThingLinkTests {

    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    SharingService sharing;

    TestUser raj;
    String trip;

    @BeforeEach
    void shareACollection() throws Exception {
        raj = users.createAndLogIn();
        trip = collections.create(raj, "Trip to Goa");
        send(post("/api/v1/collections/" + trip + "/share"), "{}").andExpect(status().isCreated());
    }

    @Test
    void everyLinkHasItsOwnRulesAndNumbers() throws Exception {
        String family = add("{\"label\": \"Family\", \"maxOpens\": 1}");
        String friends = add("{\"label\": \"Friends\"}");

        open(urlOf(1)).andExpect(status().isOk());
        open(urlOf(1)).andExpect(status().isGone());
        open(urlOf(2)).andExpect(status().isOk());

        send(patch(links() + "/" + friends), "{\"turnedOff\": true, \"label\": null}")
                .andExpect(jsonPath("$.label").value(nullValue()))
                .andExpect(jsonPath("$.share.status").value("TURNED_OFF"));
        open(urlOf(2)).andExpect(status().isGone());
        open(urlOf(0)).andExpect(status().isOk());

        show().andExpect(jsonPath("$.links[*].role", contains("MAIN", "EXTRA", "EXTRA")))
                .andExpect(jsonPath("$.links[1].label").value("Family"))
                .andExpect(jsonPath("$.links[*].share.openCount", contains(1, 1, 1)));
        mvc.perform(get(links() + "/" + family + "/analytics").with(raj))
                .andExpect(jsonPath("$.opens").value(1));
    }

    /** Only the owner may see the label, because it can say something about the people. */
    @Test
    void visitorsNeverSeeALabel() throws Exception {
        add("{\"label\": \"The loud neighbours\"}");

        look(urlOf(1)).andExpect(content().string(not(containsString("loud"))));
        open(urlOf(1)).andExpect(content().string(not(containsString("loud"))));
    }

    @Test
    void oneClickTurnsOffAllLinks() throws Exception {
        add("{}");

        send(post(links() + "/turn-off"), "").andExpect(status().isNoContent());

        for (int link : List.of(0, 1)) {
            open(urlOf(link)).andExpect(status().isGone());
        }
    }

    /** Only the open ones come back, so a link that the owner turned off before stays off. */
    @Test
    void aClosedThingOpensWithTheSameLinks() throws Exception {
        String off = add("{}");
        add("{}");
        send(patch(links() + "/" + off), "{\"turnedOff\": true}").andExpect(status().isOk());
        String door = "/api/v1/shared-by-me/COLLECTION/" + trip + "/closed";

        send(put(door), "").andExpect(status().is2xxSuccessful());
        show().andExpect(jsonPath("$.links[*].share.status", everyItem(is("TURNED_OFF"))));

        send(delete(door), "").andExpect(status().is2xxSuccessful());
        show().andExpect(jsonPath("$.links[*].share.status", contains("ACTIVE", "TURNED_OFF", "ACTIVE")));
    }

    @Test
    void theOldestLinkTakesThePlaceOfTheMainOne() throws Exception {
        add("{\"label\": \"Family\"}");
        String next = urlOf(1);

        mvc.perform(delete("/api/v1/collections/" + trip + "/share").with(raj)).andExpect(status().isNoContent());

        collections.open(raj, trip).andExpect(jsonPath("$.share.url").value(next));
        show().andExpect(jsonPath("$.links", hasSize(1)));
        open(next).andExpect(status().isOk());
    }

    @Test
    void aThingCanHaveTenLinks() throws Exception {
        for (int count = 1; count < SharingService.MAX_LINKS; count++) {
            add("{}");
        }

        send(post(links()), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_LINKS"));
    }

    @Test
    void theFirstLinkComesFromTheShareBox() throws Exception {
        String other = collections.create(raj, "Work");

        send(post("/api/v1/thing-links/COLLECTION/" + other), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_LINK_YET"));
    }

    /** Otherwise the owner could bring a bad thing back with another link. */
    @Test
    void weStopAllLinksAtOnce() throws Exception {
        String extra = add("{}");

        sharing.block(UUID.fromString(extra), BlockReason.HARMFUL);

        for (int link : List.of(0, 1)) {
            open(urlOf(link)).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));
        }

        send(post(links()), "{}").andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"));
    }

    @Test
    void aFileOpensWithEachOfItsLinks() throws Exception {
        String file = collections.uploadFile(raj, "plan-" + UUID.randomUUID() + ".txt");
        send(post("/api/v1/files/" + file + "/share"), "{}").andExpect(status().isCreated());
        String fileLinks = "/api/v1/thing-links/FILE/" + file;
        send(post(fileLinks), "{\"label\": \"Print shop\"}").andExpect(status().isCreated());
        String answer = textOf(mvc.perform(get(fileLinks).with(raj)));

        open(JsonPath.read(answer, "$.links[1].share.url"))
                .andExpect(jsonPath("$.file.name").isNotEmpty());

        mvc.perform(delete(fileLinks + "/" + JsonPath.read(answer, "$.links[0].id"))
                        .with(raj))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/files/" + file).with(raj))
                .andExpect(jsonPath("$.share.url").value((String) JsonPath.read(answer, "$.links[1].share.url")));
    }

    private String links() {
        return "/api/v1/thing-links/COLLECTION/" + trip;
    }

    private ResultActions show() throws Exception {
        return mvc.perform(get(links()).with(raj)).andExpect(status().isOk());
    }

    private String urlOf(int link) throws Exception {
        return JsonPath.read(textOf(show()), "$.links[%d].share.url".formatted(link));
    }

    /** Returns the ID of the new link. */
    private String add(String body) throws Exception {
        return JsonPath.read(textOf(send(post(links()), body).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(raj).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions look(String url) throws Exception {
        return mvc.perform(get(addressOf(url)));
    }

    private ResultActions open(String url) throws Exception {
        return mvc.perform(post(addressOf(url) + "/opens")
                .with(csrf().asHeader())
                .with(AccountTestConfiguration.from(visitor))
                // We do not count a request that does not come from a browser.
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private static String addressOf(String url) {
        return "/api/v1/shared-items" + url.substring(url.lastIndexOf('/'));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
