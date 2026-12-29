package com.veryplace.sharing.internal.links;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** A bookmark leads directly to its website, without our own page in between. So a shared collection must check it. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class DangerousBookmarksTests {

    private static final FakeWebRisk GOOGLE = new FakeWebRisk();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser raj;
    String trip;

    @DynamicPropertySource
    static void useOurGoogle(DynamicPropertyRegistry settings) {
        settings.add("veryplace.web-risk.api-key", () -> FakeWebRisk.KEY);
        settings.add("veryplace.web-risk.address", GOOGLE::address);
    }

    @BeforeEach
    void createCollection() throws Exception {
        GOOGLE.reset();
        raj = users.createAndLogIn();
        trip = collections.create(raj, "Trip to Goa");
    }

    @AfterAll
    static void stopGoogle() {
        GOOGLE.stop();
    }

    @Test
    void visitorsNeverGetADangerousWebsite() throws Exception {
        collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        collections.addNew(raj, trip, ThingKind.BOOKMARK, "Free tickets");
        GOOGLE.sayDangerous(Instant.now().plus(Duration.ofHours(1)));

        assertVisitorsSee("Hotel");
        collections
                .open(raj, trip)
                .andExpect(jsonPath("$.things[1].hiddenBecause").value("DANGEROUS_WEBSITE"));
    }

    /** Otherwise nobody could use a collection while Google is down. */
    @Test
    void visitorsGetTheWebsiteWhenGoogleDoesNotAnswer() throws Exception {
        collections.addNew(raj, trip, ThingKind.BOOKMARK, "Tickets");
        GOOGLE.fail(503);

        assertVisitorsSee("Tickets");
    }

    private void assertVisitorsSee(String name) throws Exception {
        String shared = mvc.perform(post("/api/v1/collections/" + trip + "/share")
                        .with(raj)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String url = JsonPath.read(shared, "$.url");

        String opened = mvc.perform(post("/api/v1/shared-items/" + url.substring(url.indexOf("/s/") + 3) + "/opens")
                        .with(csrf().asHeader())
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0) Chrome/140.0.0.0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        mvc.perform(get("/api/v1/shared-collection")
                        .header("X-Visit-Key", JsonPath.<String>read(opened, "$.collection.visitKey")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.things[*].name", contains(name)));
    }
}
