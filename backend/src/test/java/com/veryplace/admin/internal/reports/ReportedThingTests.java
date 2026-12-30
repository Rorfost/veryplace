package com.veryplace.admin.internal.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.email.EmailMessage;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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
import tools.jackson.databind.json.JsonMapper;

/** Reports about something that only a few people can open. The admin decides, and never sees the content. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    TestUsers.class,
    TestAdmin.class,
    FileStorageTestConfiguration.class
})
@SpringBootTest
@AutoConfigureMockMvc
class ReportedThingTests {

    private static final String CASES = "/api/v1/admin/report-cases";
    private static final String NAME = "Plan of the bank robbery";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    PeopleService people;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    TestUser owner;
    TestUser person;
    TestUser admin;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM report_cases").update();

        owner = users.createAndLogIn();
        person = users.createAndLogIn();
        admin = admins.createAndOpenArea();
    }

    @Test
    void theAdminSeesTheOwnerAndTheReportButNoContent() throws Exception {
        UUID note = createNote();
        give(AccessKind.NOTE, note);

        report(person, "NOTE", note).andExpect(status().isCreated());

        String list = send(get(CASES + "?status=NEW"), admin, null)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].kind").value("NOTE"))
                .andExpect(jsonPath("$.items[0].link", nullValue()))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String details = show(caseId())
                .andExpect(jsonPath("$.owner.id").value(owner.id().toString()))
                .andExpect(jsonPath("$.item.path", nullValue()))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF", "NOTHING_WRONG")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String reports = send(get(CASES + "/" + caseId() + "/reports"), admin, null)
                .andExpect(jsonPath("$.items[0].details").value("They plan something bad."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(list + details + reports)
                .doesNotContain(NAME)
                .doesNotContain(note.toString())
                // Also our team never learns who it was.
                .doesNotContain(person.id().toString());
    }

    @ParameterizedTest
    @EnumSource(
            value = AccessKind.class,
            names = {"NOTE", "COLLECTION", "FILE"})
    void theAdminEndsTheAccessOfAllOthers(AccessKind kind) throws Exception {
        UUID thing = create(kind);
        give(kind, thing);
        report(person, kind.name(), thing).andExpect(status().isCreated());

        decide("TURNED_OFF", "HARMFUL")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.item.status").value("BLOCKED"))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_ON")));

        open(person, kind, thing).andExpect(status().isNotFound());
        open(owner, kind, thing).andExpect(status().isOk());

        // A new invitation does not help the owner.
        TestUser somebodyElse = users.createAndLogIn();
        people.give(owner.id(), kind, thing, somebodyElse.id(), Right.VIEW);
        open(somebodyElse, kind, thing).andExpect(status().isNotFound());

        decide("TURNED_ON", null).andExpect(status().isCreated());

        open(person, kind, thing).andExpect(status().isOk());
        // It never had an open link, so it has none now.
        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ? AND turned_off_at IS NULL")
                        .param(owner.id())
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    /** A stopped collection must not open its things either. */
    @Test
    void nothingComesThroughAStoppedCollection() throws Exception {
        UUID collection = create(AccessKind.COLLECTION);
        UUID note = createNote();
        send(
                        post("/api/v1/collections/" + collection + "/things"),
                        owner,
                        Map.of("things", List.of(Map.of("kind", "NOTE", "id", note))))
                .andExpect(status().is2xxSuccessful());
        give(AccessKind.COLLECTION, collection);
        open(person, AccessKind.NOTE, note).andExpect(status().isOk());
        report(person, "COLLECTION", collection);

        decide("TURNED_OFF", "SPAM");

        open(person, AccessKind.NOTE, note).andExpect(status().isNotFound());
    }

    @Test
    void somebodyWhoOpensItThroughACollectionCanReportIt() throws Exception {
        UUID collection = create(AccessKind.COLLECTION);
        UUID note = createNote();
        send(
                post("/api/v1/collections/" + collection + "/things"),
                owner,
                Map.of("things", List.of(Map.of("kind", "NOTE", "id", note))));
        give(AccessKind.COLLECTION, collection);

        report(person, "NOTE", note).andExpect(status().isCreated());
    }

    /** Otherwise a stranger could find out what exists. */
    @Test
    void onlySomebodyWithAccessCanReport() throws Exception {
        UUID note = createNote();

        String missing = problemOf(report(person, "NOTE", UUID.randomUUID()));

        assertThat(problemOf(report(person, "NOTE", note))).isEqualTo(missing);
        assertThat(problemOf(report(owner, "NOTE", note))).isEqualTo(missing);
        assertThat(problemOf(report(person, "SECRET", note))).isEqualTo(missing);
        assertThat(jdbc.sql("SELECT count(*) FROM report_cases")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    /** The admin cannot see the note, so a reason alone does not help. */
    @Test
    void aReportAlwaysNeedsDetails() throws Exception {
        UUID note = createNote();
        give(AccessKind.NOTE, note);

        send(
                        post("/api/v1/content-reports/things"),
                        person,
                        Map.of("kind", "NOTE", "itemId", note, "reason", "SPAM", "details", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REPORT_DETAILS_NEEDED"));
    }

    @Test
    void twoPeopleReportOneCase() throws Exception {
        UUID note = createNote();
        TestUser second = users.createAndLogIn();
        give(AccessKind.NOTE, note);
        people.give(owner.id(), AccessKind.NOTE, note, second.id(), Right.VIEW);

        report(person, "NOTE", note);
        report(second, "NOTE", note);

        show(caseId()).andExpect(jsonPath("$.reportCase.reasons[0].reports").value(2));
    }

    @Test
    void theCaseEndsWhenTheOwnerDeletesTheThing() throws Exception {
        UUID note = createNote();
        give(AccessKind.NOTE, note);
        report(person, "NOTE", note);

        send(delete("/api/v1/notes/" + note), owner, null).andExpect(status().is2xxSuccessful());

        show(caseId())
                .andExpect(jsonPath("$.item", nullValue()))
                .andExpect(jsonPath("$.possibleDecisions", contains("ITEM_GONE")));
    }

    /** The thing may have no link, so only its name tells the owner which one it is. */
    @Test
    void theOwnerHearsWhatHappenedAndNeverWhoItWas() throws Exception {
        UUID note = createNote();
        give(AccessKind.NOTE, note);
        report(person, "NOTE", note);

        decide("TURNED_OFF", "HARMFUL");

        EmailMessage email = await().until(
                        () -> emails.sentTo(owner.email()).stream()
                                .filter(sent -> sent.subject().equals("We stopped the sharing of your note"))
                                .findFirst(),
                        Optional::isPresent)
                .orElseThrow();
        assertThat(String.join(" ", email.paragraphs()))
                .contains("your note \"" + NAME + "\"", "We did not look at the content")
                .doesNotContain(person.id().toString())
                .doesNotContain("They plan something bad");
    }

    private UUID create(AccessKind kind) throws Exception {
        return switch (kind) {
            case NOTE -> createNote();
            case COLLECTION -> idOf(send(post("/api/v1/collections"), owner, Map.of("name", NAME)));
            case FILE ->
                idOf(mvc.perform(multipart("/api/v1/files")
                        .file(new MockMultipartFile("file", "plan.txt", "text/plain", newContent()))
                        .with(owner)));
            default -> throw new IllegalArgumentException(kind.name());
        };
    }

    /** Never the same, because nobody can share the content of a file that we stopped. */
    private static byte[] newContent() {
        return UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8);
    }

    private UUID createNote() throws Exception {
        return idOf(send(post("/api/v1/notes"), owner, Map.of("title", NAME)));
    }

    private static UUID idOf(ResultActions created) throws Exception {
        return UUID.fromString(JsonPath.read(
                created.andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id"));
    }

    private void give(AccessKind kind, UUID thing) {
        people.give(owner.id(), kind, thing, person.id(), Right.VIEW);
    }

    private ResultActions open(TestUser user, AccessKind kind, UUID thing) throws Exception {
        return send(get("/api/v1/%ss/%s".formatted(kind.name().toLowerCase(Locale.ROOT), thing)), user, null);
    }

    private ResultActions report(TestUser user, String kind, UUID thing) throws Exception {
        return send(
                post("/api/v1/content-reports/things"),
                user,
                Map.of("kind", kind, "itemId", thing, "reason", "OTHER", "details", "They plan something bad."));
    }

    private UUID caseId() {
        return jdbc.sql("SELECT id FROM report_cases").query(UUID.class).single();
    }

    private ResultActions show(UUID caseId) throws Exception {
        return send(get(CASES + "/" + caseId), admin, null);
    }

    private ResultActions decide(String decision, String reason) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("decision", decision));

        if (reason != null) {
            body.put("reason", reason);
        }

        return send(post(CASES + "/" + caseId() + "/decisions"), admin, body);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, TestUser user, Object body) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }

        return mvc.perform(request.with(user));
    }

    private static String problemOf(ResultActions answer) throws Exception {
        String problem = answer.andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(problem, "$.code") + JsonPath.<String>read(problem, "$.detail");
    }
}
