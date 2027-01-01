package com.veryplace.export;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.account.TestUser;
import com.veryplace.common.TestPictures;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Fills an account with something of every kind, for the tests about all data of a user. */
@TestComponent
public class FullAccount {

    public static final String FILE_CONTENT = "Two seats at the window";

    /** Looks like something that a browser locked. */
    private static final String LOCKED = "bG9ja2VkLXdpdGgtYS1rZXktdGhhdC1vbmx5LXRoZS1saW5rLWhhcw_-";

    private final MockMvc mvc;
    private final JdbcClient jdbc;

    FullAccount(MockMvc mvc, JdbcClient jdbc) {
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    /** @param word is in every title and name, so a test finds it again. Only small letters */
    public void fill(TestUser user, String word) throws Exception {
        chooseUsername(user, word);
        create(user, patch("/api/v1/accounts/me/settings"), "{\"theme\": \"dark\"}");
        upload(
                user,
                "/api/v1/accounts/me/photo",
                new MockMultipartFile("file", TestPictures.draw("png", 300, 200, Color.BLUE)));

        String tag = create(user, post("/api/v1/tags"), "{\"name\": \"%s tag\"}".formatted(word));
        fillOldFolders(user, word);
        fillStorageLimit(user);
        fillAccess(user);

        String note = create(user, post("/api/v1/notes"), """
                {"title": "%s plan", "tagIds": ["%s"], "content": {"type": "doc", "content": [
                    {"type": "paragraph", "content": [
                        {"type": "text", "text": "Pack the "},
                        {"type": "text", "text": "tent", "marks": [{"type": "bold"}]}
                    ]}
                ]}}
                """.formatted(word, tag));
        create(user, post("/api/v1/notes/{noteId}/share", note), "{}");
        create(user, post("/api/v1/tasks"), """
                {"title": "%s task", "description": "Ask Ravi", "priority": "HIGH", "tagIds": ["%s"],
                    "due": {"date": "2030-01-05", "time": "09:30"}, "reminder": {"kind": "HOUR_BEFORE"}}
                """.formatted(word, tag));
        String bookmark = create(user, post("/api/v1/bookmarks"), """
                {"url": "https://a.example/%s", "title": "%s hotel", "description": "Near the <beach>",
                    "tagIds": ["%s"]}
                """.formatted(word, word, tag));

        create(
                user,
                post("/api/v1/links"),
                "{\"targetUrl\": \"https://b.example/%s\", \"maxOpens\": 5}".formatted(word));
        create(
                user,
                post("/api/v1/texts"),
                "{\"title\": \"%s text\", \"content\": \"First\\nSecond\"}".formatted(word));
        create(
                user,
                post("/api/v1/secrets"),
                "{\"label\": \"%s wifi\", \"encryptedText\": \"%s\"}".formatted(word, LOCKED));

        String file = uploadFile(user, word + " tickets.txt");
        String collection = create(
                user,
                post("/api/v1/collections"),
                "{\"name\": \"%s collection\", \"description\": \"All about it\"}".formatted(word));
        create(user, post("/api/v1/collections/{collectionId}/things", collection), """
                {"things": [{"kind": "NOTE", "id": "%s"}, {"kind": "FILE", "id": "%s"}, {"kind": "BOOKMARK", "id": "%s"}]}
                """.formatted(
                        note, file, bookmark));
        create(user, post("/api/v1/files/{fileId}/share", file), "{}");
        fillSections(user, collection);
        fillCoverAndFollow(user, collection);
        fillProfile(user, word, note);
        fillVoteAndWork(user, word, collection);
        fillCommunity(user, word, collection);

        String feedback = create(
                user, post("/api/v1/feedback"), "{\"kind\": \"IDEA\", \"message\": \"%s idea\"}".formatted(word));
        upload(
                user,
                "/api/v1/feedback/" + feedback + "/screenshot",
                new MockMultipartFile("file", TestPictures.draw("png", 300, 200, Color.BLUE)));
    }

    private void fillCommunity(TestUser user, String word, String collection) throws Exception {
        create(
                user,
                post("/api/v1/collections/{collectionId}/comments", collection),
                "{\"text\": \"%s comment\"}".formatted(word));

        UUID author = jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Ravi') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();
        jdbc.sql("INSERT INTO people_followers (account_id, followed_id) VALUES (?, ?)")
                .params(user.id(), author)
                .update();

        // Nobody can say thank you for the own collection, but the row looks the same.
        for (String table : List.of("collection_thanks", "collection_saves")) {
            jdbc.sql("INSERT INTO %s (collection_id, account_id) VALUES (?, ?)".formatted(table))
                    .params(UUID.fromString(collection), user.id())
                    .update();
        }
    }

    private void fillVoteAndWork(TestUser user, String word, String collection) throws Exception {
        String vote = create(user, post("/api/v1/collections/{collectionId}/votes", collection), """
                {"about": "ANSWERS", "way": "CHOOSE", "answers": [{"text": "Friday"}, {"text": "Sunday"}], "rules": {
                    "question": "%s day?", "showsNames": true, "showsResult": "ALWAYS",
                    "visitorsSeeResult": false, "onlyPeople": false, "peopleAddAnswers": false}}
                """.formatted(word));
        String answer = jdbc.sql("SELECT id FROM vote_answers WHERE vote_id = ? AND text = 'Friday'")
                .param(UUID.fromString(vote))
                .query(String.class)
                .single();
        create(
                user,
                put("/api/v1/votes/{voteId}/my-vote", vote),
                "{\"choices\": [{\"answerId\": \"%s\", \"choice\": \"YES\"}]}".formatted(answer));

        String place = jdbc.sql("SELECT id FROM collection_things WHERE collection_id = ? ORDER BY position LIMIT 1")
                .param(UUID.fromString(collection))
                .query(String.class)
                .single();
        create(
                user,
                post("/api/v1/collections/{collectionId}/given-work", collection),
                "{\"placeIds\": [\"%s\"]}".formatted(place));
        create(
                user,
                put("/api/v1/email-settings"),
                "{\"work\": false, \"votes\": true, \"waitingThings\": true, \"follows\": true}");
    }

    private void fillCoverAndFollow(TestUser user, String collection) throws Exception {
        byte[] picture = TestPictures.draw("png", 40, 30, Color.BLUE);
        upload(
                user,
                "/api/v1/collections/" + collection + "/cover",
                new MockMultipartFile("file", "a.png", "image/png", picture));

        // Nobody follows the own collection, but the row looks the same.
        jdbc.sql("""
                INSERT INTO collection_followers (collection_id, account_id, stop_key)
                VALUES (?, ?, ?)
                """)
                .params(
                        UUID.fromString(collection),
                        user.id(),
                        UUID.randomUUID().toString())
                .update();
    }

    private void fillProfile(TestUser user, String word, String note) throws Exception {
        create(user, patch("/api/v1/my-profile"), "{\"about\": \"%s about me\"}".formatted(word));
        create(user, put("/api/v1/my-profile/links"), "{\"links\": [{\"url\": \"github.com/%s\"}]}".formatted(word));
        create(user, put("/api/v1/my-profile/things/NOTE/{noteId}", note), "");
    }

    private void fillSections(TestUser user, String collection) throws Exception {
        create(user, post("/api/v1/collections/{collectionId}/sections", collection), "{\"title\": \"Day 1\"}");
        create(user, patch("/api/v1/collections/{collectionId}", collection), "{\"hasSteps\": true}");

        String opened = mvc.perform(
                        get("/api/v1/collections/{collectionId}", collection).with(user))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        create(
                user,
                put("/api/v1/collections/{collectionId}/ticks", collection),
                "{\"placeIds\": [\"%s\"], \"isTicked\": true}"
                        .formatted(JsonPath.<String>read(opened, "$.things[0].placeId")));
    }

    /** From before the collections. Nothing makes them anymore, but their tables still exist. */
    private void fillOldFolders(TestUser user, String word) {
        for (String table : List.of("note_folders", "bookmark_folders")) {
            jdbc.sql("INSERT INTO %s (account_id, name) VALUES (?, ?)".formatted(table))
                    .params(user.id(), word)
                    .update();
        }
    }

    /** Only the admin can give a user another limit. */
    private void fillStorageLimit(TestUser user) {
        jdbc.sql("INSERT INTO storage_limits (account_id, max_bytes) VALUES (?, 1000000000)")
                .param(user.id())
                .update();
    }

    /** Somebody else shared a note with this user, and this user shares one, blocked a person and closed a note. */
    private void fillAccess(TestUser user) {
        jdbc.sql("""
                INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                VALUES ('NOTE', uuidv7(), uuidv7(), ?, 'VIEW')
                """).param(user.id()).update();
        jdbc.sql("""
                INSERT INTO access_people (kind, item_id, owner_id, email, access_right)
                VALUES ('NOTE', uuidv7(), ?, 'friend@example.com', 'VIEW')
                """).param(user.id()).update();
        jdbc.sql("INSERT INTO access_blocks (account_id, blocked_id) VALUES (?, uuidv7())")
                .param(user.id())
                .update();
        jdbc.sql("INSERT INTO access_closed (owner_id, kind, item_id, had_link) VALUES (?, 'NOTE', uuidv7(), TRUE)")
                .param(user.id())
                .update();
        jdbc.sql("INSERT INTO access_copies_off (owner_id, kind, item_id) VALUES (?, 'NOTE', uuidv7())")
                .param(user.id())
                .update();
    }

    /** @param start only small letters */
    public void chooseUsername(TestUser user, String start) throws Exception {
        String username = start + randomLetters();

        create(user, patch("/api/v1/accounts/me/username"), "{\"username\": \"%s\"}".formatted(username));
    }

    /** Returns the ID of the file. */
    public String uploadFile(TestUser user, String name) throws Exception {
        return uploadFile(user, name, FILE_CONTENT);
    }

    /** Returns the ID of the file. */
    public String uploadFile(TestUser user, String name, String content) throws Exception {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        String answer = upload(user, "/api/v1/files", new MockMultipartFile("file", name, "text/plain", bytes));

        return JsonPath.read(answer, "$.id");
    }

    /** Returns the ID of the new thing, or nothing when it has none. */
    public String create(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        String answer = mvc.perform(request.with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is2xxSuccessful())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        return answer.contains("\"id\"") ? idIn(answer) : null;
    }

    private static String idIn(String answer) {
        Object found = JsonPath.read(answer, "$..id");

        return ((List<?>) found).getFirst().toString();
    }

    private String upload(TestUser user, String address, MockMultipartFile file) throws Exception {
        return mvc.perform(multipart(address).file(file).with(user))
                .andExpect(status().is2xxSuccessful())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    /** Two tests must not want the same username. */
    private static String randomLetters() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
