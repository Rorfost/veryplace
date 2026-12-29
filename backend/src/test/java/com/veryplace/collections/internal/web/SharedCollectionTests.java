package com.veryplace.collections.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** From making a link to a collection until a visitor uses what is in it. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class SharedCollectionTests {

    private static final String SHARED = "/api/v1/shared-collection";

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

    @Autowired
    SharingService sharing;

    TestUser raj;
    String trip;

    @BeforeEach
    void createCollection() throws Exception {
        raj = users.createAndLogIn();
        trip = collections.create(raj, "Trip to Goa");
    }

    // The owner

    @Test
    void sharesACollection() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 3}")
                .andExpect(status().isCreated())
                // 22 characters, so nobody can guess it.
                .andExpect(jsonPath("$.url", matchesPattern("http://localhost:3000/s/[a-z0-9]{22}"))));

        collections
                .open(raj, trip)
                .andExpect(jsonPath("$.share.url").value(url))
                .andExpect(jsonPath("$.share.maxOpens").value(3));
        mvc.perform(get("/api/v1/collections").with(raj))
                .andExpect(jsonPath("$.items[0].isShared").value(true));

        share("{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COLLECTION_ALREADY_SHARED"));
    }

    @Test
    void aNewCollectionIsPrivate() throws Exception {
        collections.open(raj, trip).andExpect(jsonPath("$.share", nullValue()));
        mvc.perform(get("/api/v1/collections").with(raj))
                .andExpect(jsonPath("$.items[0].isShared").value(false));

        for (var request : List.of(
                json(patch(shareAddress()), "{\"maxOpens\": 5}"),
                delete(shareAddress()),
                get("/api/v1/collections/" + trip + "/analytics"),
                get("/api/v1/collections/" + trip + "/qr-code"))) {

            mvc.perform(request.with(raj))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COLLECTION_NOT_SHARED"));
        }
    }

    @Test
    void ownersSeeTheNumbersAndGetAQrCode() throws Exception {
        visit(urlOf(share("{}")));

        mvc.perform(get("/api/v1/collections/" + trip + "/analytics").with(raj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opens").value(1));
        mvc.perform(get("/api/v1/collections/" + trip + "/qr-code").with(raj))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
    }

    // One visit

    @Test
    void nobodySeesWhatIsInItBeforeOpeningIt() throws Exception {
        collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String url = urlOf(share("{}"));

        look(url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("COLLECTION"))
                .andExpect(content().string(not(containsString("Goa"))));
        collections.open(raj, trip).andExpect(jsonPath("$.share.openCount").value(0));
    }

    @Test
    void oneVisitCountsOnce() throws Exception {
        String note = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String key = visit(urlOf(share("{\"password\": \"goa2026\", \"maxOpens\": 1}")), "{\"password\": \"goa2026\"}");

        for (int i = 0; i < 3; i++) {
            show(key).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Trip to Goa"));
            readNote(key, note).andExpect(status().isOk());
        }

        collections.open(raj, trip).andExpect(jsonPath("$.share.openCount").value(1));
    }

    @Test
    void theKeyIsNeededAndEndsAfterADay() throws Exception {
        String key = visit(urlOf(share("{}")));

        assertEnded(show("a".repeat(43)));
        mvc.perform(asVisitor(get(SHARED))).andExpect(status().isBadRequest());

        jdbc.sql("UPDATE shared_visits SET expires_at = now() - INTERVAL '1 minute' WHERE shared_item_id = ?")
                .param(linkId())
                .update();
        assertEnded(show(key));
    }

    @Test
    void aNewPasswordEndsAllVisits() throws Exception {
        String key = visit(urlOf(share("{}")));

        changeShare("{\"maxOpens\": 20}").andExpect(status().isOk());
        show(key).andExpect(status().isOk());

        changeShare("{\"password\": \"goa2026\"}").andExpect(status().isOk());
        assertEnded(show(key));
    }

    @Test
    void onlyMeEndsEverythingAtOnce() throws Exception {
        String note = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String file = collections.addNew(raj, trip, ThingKind.FILE, "tickets.txt");
        String key = visit(urlOf(share("{}")));
        String download = downloadAddress(key, file);

        changeShare("{\"turnedOff\": true}").andExpect(status().isOk());

        show(key).andExpect(status().isGone());
        readNote(key, note).andExpect(status().isGone());
        startDownload(key, file).andExpect(status().isGone());
        mvc.perform(asVisitor(get(download))).andExpect(status().isGone());

        changeShare("{\"turnedOff\": false}").andExpect(status().isOk());
        show(key).andExpect(status().isOk());
    }

    @Test
    void aCollectionInTheTrashIsClosedAndComesBack() throws Exception {
        String url = urlOf(share("{}"));
        String key = visit(url);

        mvc.perform(delete("/api/v1/collections/" + trip).with(raj)).andExpect(status().isNoContent());
        look(url).andExpect(status().isGone());
        show(key).andExpect(status().isGone());

        mvc.perform(post("/api/v1/collections/" + trip + "/restore").with(raj)).andExpect(status().isOk());
        show(key).andExpect(status().isOk());

        mvc.perform(delete("/api/v1/collections/" + trip).with(raj));
        mvc.perform(delete("/api/v1/trash/COLLECTION/" + trip).with(raj)).andExpect(status().isNoContent());
        look(url).andExpect(status().isNotFound());
    }

    /** The link of a single thing can have another password, so it must not open the collection. */
    @Test
    void theLinksOfACollectionAndOfItsThingsAreIndependent() throws Exception {
        String note = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        mvc.perform(json(post("/api/v1/notes/" + note + "/share"), "{\"password\": \"other2026\"}")
                        .with(raj))
                .andExpect(status().isCreated());
        String key = visit(urlOf(share("{}")));

        readNote(key, note).andExpect(jsonPath("$.title").value("Hotel"));

        mvc.perform(delete(shareAddress()).with(raj)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notes/" + note).with(raj))
                .andExpect(jsonPath("$.share.status").value("ACTIVE"));
    }

    // What visitors get

    @ParameterizedTest
    @EnumSource
    void everyKindCanBeSeen(ThingKind kind) throws Exception {
        collections.addNew(raj, trip, kind, "goa.example");
        String key = visit(urlOf(share("{}")));

        show(key).andExpect(jsonPath("$.things[*].kind", contains(kind.name())));
    }

    @Test
    void visitorsAlwaysSeeItAsItIsNow() throws Exception {
        String key = visit(urlOf(share("{}")));
        show(key).andExpect(jsonPath("$.things", empty()));

        String hotel = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        show(key).andExpect(jsonPath("$.things[*].name", contains("Hotel")));

        mvc.perform(delete("/api/v1/notes/" + hotel).with(raj));
        show(key).andExpect(jsonPath("$.things", empty()));
        readNote(key, hotel).andExpect(status().isNotFound());
    }

    /** The tags and the priority say something about the owner, and the priority often about other people. */
    @Test
    void visitorsGetOnlyWhatBelongsToTheThing() throws Exception {
        String task = collections.addNew(raj, trip, ThingKind.TASK, "Book the train");
        mvc.perform(json(
                                patch("/api/v1/tasks/" + task),
                                "{\"priority\": \"HIGH\", \"description\": \"%s\"}".formatted("Ask Ravi. ".repeat(40)))
                        .with(raj))
                .andExpect(status().isOk());
        String key = visit(urlOf(share("{}")));

        String answer = textOf(show(key));

        assertThat(JsonPath.<Map<String, Object>>read(answer, "$.things[0]"))
                .containsOnlyKeys("placeId", "sectionId", "kind", "id", "name", "text", "url", "file", "task");
        assertThat(JsonPath.<Map<String, Object>>read(answer, "$.things[0].task"))
                .containsOnlyKeys("isDone", "dueDate", "dueTime");
        assertThat(JsonPath.<String>read(answer, "$.things[0].text")).hasSizeGreaterThan(390);
        assertThat(answer).doesNotContain("HIGH", raj.email(), raj.id().toString(), trip);
    }

    @Test
    void theNameOfTheOwnerIsVisibleOnlyWhenTheOwnerWantsIt() throws Exception {
        String key = visit(urlOf(share("{}")));
        show(key).andExpect(jsonPath("$.owner", nullValue()));

        changeCollection("{\"showsOwner\": true}");

        show(key)
                .andExpect(jsonPath("$.owner.name").isNotEmpty())
                .andExpect(content().string(not(containsString(raj.email()))));
    }

    @Test
    void privateThingsAreHiddenAndNothingSaysThatTheyExist() throws Exception {
        collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String gift = collections.addNew(raj, trip, ThingKind.NOTE, "Gift for Ravi");
        String receipt = collections.addNew(raj, trip, ThingKind.FILE, "receipt.txt");
        String section = createSection("Secret plans");
        changePlace(gift, "{\"isPrivate\": true, \"sectionId\": \"%s\"}".formatted(section));
        changePlace(receipt, "{\"isPrivate\": true}");
        String key = visit(urlOf(share("{}")));

        show(key).andExpect(jsonPath("$.things[*].name", contains("Hotel"))).andExpect(jsonPath("$.sections", empty()));
        readNote(key, gift).andExpect(status().isNotFound());
        startDownload(key, receipt).andExpect(status().isNotFound());
        collections.open(raj, trip).andExpect(jsonPath("$.things[?(@.isPrivate == true)]", hasSize(2)));

        changePlace(gift, "{\"isPrivate\": false}");
        show(key).andExpect(jsonPath("$.things[*].name", contains("Hotel", "Gift for Ravi")));
        readNote(key, gift).andExpect(status().isOk());
    }

    @Test
    void cannotReachAThingThatIsNotInTheCollection() throws Exception {
        String note = collections.createThing(raj, ThingKind.NOTE, "Diary");
        String file = collections.createThing(raj, ThingKind.FILE, "salary.txt");
        String key = visit(urlOf(share("{}")));

        readNote(key, note).andExpect(status().isNotFound());
        startDownload(key, file).andExpect(status().isNotFound());
    }

    // Files

    @Test
    void visitorsGetAFileAsLongAsTheyMaySeeIt() throws Exception {
        String file = collections.addNew(raj, trip, ThingKind.FILE, "tickets.txt");
        String key = visit(urlOf(share("{}")));

        String download = downloadAddress(key, file);
        mvc.perform(asVisitor(get(download)))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[] {1, 2, 3}));

        changePlace(file, "{\"isPrivate\": true}");
        mvc.perform(asVisitor(get(download))).andExpect(status().isGone());
    }

    @Test
    void aProgramStaysPrivateAndTheOwnerReadsWhy() throws Exception {
        String program = collections.addNew(raj, trip, ThingKind.FILE, "game.exe");
        assertHidden(program, null);

        String key = visit(urlOf(share("{}")));

        show(key).andExpect(jsonPath("$.things", empty()));
        startDownload(key, program).andExpect(status().isNotFound());
        assertHidden(program, "PROGRAM");
    }

    @Test
    void aBlockedFileCannotComeBackInACollection() throws Exception {
        byte[] harmful = UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8);
        String blocked = upload("harmful.txt", harmful);
        mvc.perform(json(post("/api/v1/files/" + blocked + "/share"), "{}").with(raj))
                .andExpect(status().isCreated());
        sharing.block(linkId(), BlockReason.HARMFUL);

        String copy = upload("copy.txt", harmful);
        collections.add(raj, trip, ThingKind.FILE, blocked, copy).andExpect(status().isNoContent());
        String key = visit(urlOf(share("{}")));

        show(key).andExpect(jsonPath("$.things", empty()));
        startDownload(key, copy).andExpect(status().isNotFound());
        assertHidden(copy, "BLOCKED");
    }

    @Test
    void aNoteWithABlockedLinkCannotComeBackInACollection() throws Exception {
        String note = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        mvc.perform(json(post("/api/v1/notes/" + note + "/share"), "{}").with(raj));
        sharing.block(linkId(), BlockReason.HARMFUL);
        String key = visit(urlOf(share("{}")));

        show(key).andExpect(jsonPath("$.things", empty()));
        readNote(key, note).andExpect(status().isNotFound());
        assertHidden(note, "BLOCKED");
    }

    // Short links and texts

    /** The name of a link can be its website, so nobody would need the password. */
    @Test
    void aLinkWithAPasswordShowsOnlyItsAddress() throws Exception {
        String link = collections.addNew(raj, trip, ThingKind.LINK, "secret-party.example");
        mvc.perform(json(patch("/api/v1/links/" + link), "{\"password\": \"goa2026\"}")
                        .with(raj))
                .andExpect(status().isOk());
        String key = visit(urlOf(share("{}")));

        show(key)
                .andExpect(jsonPath("$.things[0].url", containsString("/s/")))
                .andExpect(jsonPath("$.things[0].name", nullValue()))
                .andExpect(content().string(not(containsString("secret-party"))));
    }

    @Test
    void aClosedLinkIsNotThere() throws Exception {
        String link = collections.addNew(raj, trip, ThingKind.LINK, "goa.example");
        mvc.perform(json(patch("/api/v1/links/" + link), "{\"turnedOff\": true}")
                        .with(raj))
                .andExpect(status().isOk());

        show(visit(urlOf(share("{}")))).andExpect(jsonPath("$.things", empty()));
        assertHidden(link, "LINK_CLOSED");
    }

    // Spam

    @Test
    void aNewAccountCanShowOnlySomeWebsites() throws Exception {
        for (int i = 1; i <= 21; i++) {
            collections.addNew(raj, trip, ThingKind.BOOKMARK, "Website " + i);
        }

        String key = visit(urlOf(share("{}")));
        String last = collections.read(raj, trip, "id").getLast();

        show(key).andExpect(jsonPath("$.things", hasSize(20)));
        assertHidden(last, "NEW_ACCOUNT");

        jdbc.sql("UPDATE accounts SET created_at = now() - INTERVAL '1 year' WHERE id = ?")
                .param(raj.id())
                .update();
        show(key).andExpect(jsonPath("$.things", hasSize(21)));
        assertHidden(last, null);
    }

    // Steps

    @Test
    void everybodyTicksOffThingsAloneAndTheOwnerNeverSeesIt() throws Exception {
        String hotel = collections.addNew(raj, trip, ThingKind.NOTE, "Hotel");
        String place = collections.findPlace(raj, trip, hotel);
        changeCollection("{\"hasSteps\": true}");
        String key = visit(urlOf(share("{}")));
        TestUser ravi = users.createAndLogIn();
        TestUser meera = users.createAndLogIn();

        mvc.perform(ticks(key, place)).andExpect(status().isUnauthorized());
        mvc.perform(ticks(key, place).with(ravi)).andExpect(status().isNoContent());

        show(key).andExpect(jsonPath("$.hasSteps").value(true)).andExpect(jsonPath("$.tickedPlaceIds", nullValue()));
        mvc.perform(showRequest(key).with(ravi)).andExpect(jsonPath("$.tickedPlaceIds", contains(place)));
        mvc.perform(showRequest(key).with(meera)).andExpect(jsonPath("$.tickedPlaceIds", empty()));
        collections.open(raj, trip).andExpect(jsonPath("$.tickedPlaceIds", empty()));
    }

    // Requests

    private String upload(String name, byte[] bytes) throws Exception {
        var file = new MockMultipartFile("file", name, "text/plain", bytes);

        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/files").file(file).with(raj))), "$.id");
    }

    private void assertHidden(String thingId, String reason) throws Exception {
        List<String> found = JsonPath.read(
                textOf(collections.open(raj, trip)), "$.things[?(@.id == '%s')].hiddenBecause".formatted(thingId));

        assertThat(found).containsExactly(reason);
    }

    private String createSection(String title) throws Exception {
        return JsonPath.read(
                textOf(mvc.perform(
                        json(post("/api/v1/collections/" + trip + "/sections"), "{\"title\": \"%s\"}".formatted(title))
                                .with(raj))),
                "$.id");
    }

    private void changePlace(String thingId, String changes) throws Exception {
        String place = collections.findPlace(raj, trip, thingId);

        mvc.perform(json(patch("/api/v1/collections/%s/things/%s".formatted(trip, place)), changes)
                        .with(raj))
                .andExpect(status().isNoContent());
    }

    private void changeCollection(String changes) throws Exception {
        mvc.perform(json(patch("/api/v1/collections/" + trip), changes).with(raj))
                .andExpect(status().isOk());
    }

    private String shareAddress() {
        return "/api/v1/collections/" + trip + "/share";
    }

    private ResultActions share(String rules) throws Exception {
        return mvc.perform(json(post(shareAddress()), rules).with(raj));
    }

    private ResultActions changeShare(String changes) throws Exception {
        return mvc.perform(json(patch(shareAddress()), changes).with(raj));
    }

    private ResultActions look(String url) throws Exception {
        return mvc.perform(asVisitor(get(apiAddressOf(url))));
    }

    private String visit(String url) throws Exception {
        return visit(url, "{}");
    }

    /** Opens the link. Returns the key of the visit. */
    private String visit(String url, String body) throws Exception {
        ResultActions opened = mvc.perform(
                        asVisitor(json(post(apiAddressOf(url) + "/opens"), body).with(csrf().asHeader())))
                .andExpect(status().isOk());

        return JsonPath.read(textOf(opened), "$.collection.visitKey");
    }

    private MockHttpServletRequestBuilder showRequest(String key) {
        return asVisitor(get(SHARED)).header("X-Visit-Key", key);
    }

    private ResultActions show(String key) throws Exception {
        return mvc.perform(showRequest(key));
    }

    private ResultActions readNote(String key, String noteId) throws Exception {
        return mvc.perform(asVisitor(get(SHARED + "/notes/" + noteId)).header("X-Visit-Key", key));
    }

    private ResultActions startDownload(String key, String fileId) throws Exception {
        return mvc.perform(asVisitor(post(SHARED + "/files/" + fileId + "/downloads"))
                .with(csrf().asHeader())
                .header("X-Visit-Key", key));
    }

    private String downloadAddress(String key, String fileId) throws Exception {
        return JsonPath.read(textOf(startDownload(key, fileId).andExpect(status().isOk())), "$.downloadUrl");
    }

    private MockHttpServletRequestBuilder ticks(String key, String placeId) {
        return json(
                        asVisitor(put(SHARED + "/ticks")),
                        "{\"placeIds\": [\"%s\"], \"isTicked\": true}".formatted(placeId))
                .with(csrf().asHeader())
                .header("X-Visit-Key", key);
    }

    private MockHttpServletRequestBuilder asVisitor(MockHttpServletRequestBuilder request) {
        return request.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36")
                .with(sent -> {
                    sent.setRemoteAddr(visitor);

                    return sent;
                });
    }

    private static void assertEnded(ResultActions answer) throws Exception {
        answer.andExpect(status().isGone()).andExpect(jsonPath("$.code").value("VISIT_ENDED"));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String apiAddressOf(String url) {
        return "/api/v1/shared-items/" + url.substring(url.indexOf("/s/") + 3);
    }

    private static String urlOf(ResultActions shared) throws Exception {
        return JsonPath.read(textOf(shared), "$.url");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /** The newest link of the owner. */
    private UUID linkId() {
        return jdbc.sql("SELECT id FROM shared_items WHERE account_id = ? ORDER BY created_at DESC LIMIT 1")
                .param(raj.id())
                .query(UUID.class)
                .single();
    }
}
