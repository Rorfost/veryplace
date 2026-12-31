package com.veryplace.collections;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.account.TestUser;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Creates collections and things of every kind for tests, with the real API. */
@TestComponent
public class TestCollections {

    private static final String COLLECTIONS = "/api/v1/collections";

    private final MockMvc mvc;

    TestCollections(MockMvc mvc) {
        this.mvc = mvc;
    }

    /** An empty collection, without the API. Returns its ID. */
    public static UUID insert(JdbcClient jdbc, UUID ownerId) {
        return jdbc.sql("INSERT INTO collections (account_id, name) VALUES (?, ?) RETURNING id")
                .params(ownerId, "Trip " + UUID.randomUUID())
                .query(UUID.class)
                .single();
    }

    /** The same with one thing. */
    public static UUID insertWith(JdbcClient jdbc, UUID ownerId, ThingKind kind, UUID thingId) {
        UUID collectionId = insert(jdbc, ownerId);

        jdbc.sql("INSERT INTO collection_things (collection_id, kind, thing_id, position) VALUES (?, ?, ?, 1)")
                .params(collectionId, kind.name(), thingId)
                .update();

        return collectionId;
    }

    /** Returns its ID. */
    public String create(TestUser user, String name) throws Exception {
        return JsonPath.read(send(user, post(COLLECTIONS), "{\"name\": \"%s\"}".formatted(name)), "$.id");
    }

    /** Creates a thing outside of every collection. Returns its ID. */
    public String createThing(TestUser user, ThingKind kind, String name) throws Exception {
        String title = "{\"title\": \"%s\"}".formatted(name);

        return switch (kind) {
            case NOTE -> JsonPath.read(send(user, post("/api/v1/notes"), title), "$.id");
            case TASK -> JsonPath.read(send(user, post("/api/v1/tasks"), title), "$.id");
            case BOOKMARK ->
                JsonPath.read(
                        send(user, post("/api/v1/bookmarks"), """
                                {"url": "https://a.example/%s", "title": "%s"}
                                """.formatted(UUID.randomUUID(), name)), "$.bookmark.id");
            case FILE -> uploadFile(user, name);
            case LINK ->
                JsonPath.read(
                        send(user, post("/api/v1/links"), "{\"targetUrl\": \"https://%s\"}".formatted(name)), "$.id");
            case TEXT -> JsonPath.read(send(user, post("/api/v1/texts"), """
                                {"title": "%s", "content": "First\\nSecond"}
                                """.formatted(name)), "$.id");
        };
    }

    public String uploadFile(TestUser user, String name) throws Exception {
        var file = new MockMultipartFile("file", name, "text/plain", new byte[] {1, 2, 3});

        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/files").file(file).with(user))), "$.id");
    }

    public ResultActions add(TestUser user, String collectionId, ThingKind kind, String... thingIds) throws Exception {
        String things = Stream.of(thingIds)
                .map(id -> "{\"kind\": \"%s\", \"id\": \"%s\"}".formatted(kind, id))
                .collect(Collectors.joining(", "));

        return mvc.perform(post(COLLECTIONS + "/" + collectionId + "/things")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"things\": [%s]}".formatted(things)));
    }

    /** A new thing in a collection. Returns the ID of the thing. */
    public String addNew(TestUser user, String collectionId, ThingKind kind, String name) throws Exception {
        String thingId = createThing(user, kind, name);
        add(user, collectionId, kind, thingId).andExpect(status().isNoContent());

        return thingId;
    }

    public ResultActions open(TestUser user, String collectionId) throws Exception {
        return mvc.perform(get(COLLECTIONS + "/" + collectionId).with(user));
    }

    /** One value of all things in a collection, such as "name", in their order. */
    public List<String> read(TestUser user, String collectionId, String field) throws Exception {
        return JsonPath.read(textOf(open(user, collectionId)), "$.things[*]." + field);
    }

    /** The place of a thing in a collection. */
    public String findPlace(TestUser user, String collectionId, String thingId) throws Exception {
        List<String> found =
                JsonPath.read(textOf(open(user, collectionId)), "$.things[?(@.id == '%s')].placeId".formatted(thingId));

        return found.getFirst();
    }

    /** Shares it with a link and opens this link. Returns the key of the visit. */
    public String visit(TestUser owner, String collectionId) throws Exception {
        String url = JsonPath.read(send(owner, post(COLLECTIONS + "/" + collectionId + "/share"), "{}"), "$.url");
        String answer = textOf(mvc.perform(post("/api/v1/shared-items" + url.substring(url.lastIndexOf('/')) + "/opens")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk()));

        return JsonPath.read(answer, "$.collection.visitKey");
    }

    private String send(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        return textOf(mvc.perform(request.with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is2xxSuccessful()));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
