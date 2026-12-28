package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.internal.service.SharedFileService;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** From making a link to a file until a visitor has the file. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
class FileShareTests {

    private static final String BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36";

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    SharingService sharing;

    @Autowired
    SharedFileService sharedFiles;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    FakeFileStorage storage;

    TestUser asha;
    String fileId;

    /** Different in each test, because a blocked file blocks all copies. */
    String content = "photo " + UUID.randomUUID();

    @BeforeEach
    void uploadAFile() throws Exception {
        asha = users.createAndLogIn();
        fileId = upload("goa.jpg");
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    // The owner

    @Test
    void sharesAFile() throws Exception {
        share("{}")
                .andExpect(status().isCreated())
                // 22 characters, so nobody can guess it.
                .andExpect(jsonPath("$.url", matchesPattern("http://localhost:3000/s/[a-z0-9]{22}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.name", nullValue()))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.openCount").value(0));
    }

    @Test
    void theFileAndTheListShowTheLink() throws Exception {
        String privateFile = upload("private.txt");
        String url = urlOf(share("{\"maxOpens\": 3}"));

        mvc.perform(get("/api/v1/files/" + fileId).with(asha))
                .andExpect(jsonPath("$.share.url").value(url))
                .andExpect(jsonPath("$.share.maxOpens").value(3));

        mvc.perform(get("/api/v1/files").with(asha))
                .andExpect(jsonPath("$.items[0].id").value(privateFile))
                .andExpect(jsonPath("$.items[0].share", nullValue()))
                .andExpect(jsonPath("$.items[1].share.url").value(url));
    }

    @Test
    void aNewNameOfTheFileKeepsItsLink() throws Exception {
        String url = urlOf(share("{}"));

        rename("beach.jpg").andExpect(jsonPath("$.share.url").value(url));

        look(url).andExpect(jsonPath("$.file.name").value("beach.jpg"));
    }

    @Test
    void oneFileHasOnlyOneLink() throws Exception {
        share("{}");

        share("{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FILE_ALREADY_SHARED"));
        assertThat(countLinks()).isEqualTo(1);
    }

    /** Somebody clicks twice, or has two tabs. */
    @Test
    void twoClicksAtTheSameMomentMakeOneLink() {
        List<Integer> answers = IntStream.range(0, 4)
                .parallel()
                .mapToObj(_ -> statusOf(shareRequest("{}")))
                .sorted()
                .toList();

        assertThat(answers).containsExactly(201, 409, 409, 409);
        assertThat(countLinks()).isEqualTo(1);
    }

    @Test
    void checksTheRulesLikeForALink() throws Exception {
        share("{\"expiresAt\": \"2020-01-01T00:00:00Z\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_END_DATE"));
        share("{\"maxOpens\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_OPEN_LIMIT"));
        share("{\"name\": \"my trip\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        assertThat(countLinks()).isZero();
    }

    @Test
    void aFileCanHaveItsOwnName() throws Exception {
        String username = chooseUsername();

        String url = urlOf(share("{\"name\": \"Goa-Photo\"}"));

        assertThat(url).endsWith("/s/" + username + "/goa-photo");
        download(open(url, "{}")).andExpect(content().string(content));
    }

    @Test
    void ownersCanChangeTheName() throws Exception {
        String username = chooseUsername();
        String url = urlOf(share("{}"));

        change("{\"name\": \"Goa-Photo\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(endsWith("/s/" + username + "/goa-photo")));

        // The first link stays, because somebody can have it already.
        look(url).andExpect(status().isOk());
    }

    @Test
    void ownersCanChangeTheRules() throws Exception {
        String url = urlOf(share("{}"));

        change("{\"password\": \"goa2026\", \"maxOpens\": 5}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(jsonPath("$.maxOpens").value(5));
        change("{\"password\": null}").andExpect(jsonPath("$.hasPassword").value(false));
        change("{\"turnedOff\": true}").andExpect(jsonPath("$.status").value("TURNED_OFF"));

        look(url).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
    }

    @Test
    void aPrivateFileHasNoLinkToChange() throws Exception {
        for (var request : List.of(
                changeRequest("{\"maxOpens\": 5}"),
                delete("/api/v1/files/" + fileId + "/share"),
                get("/api/v1/files/" + fileId + "/analytics"),
                get("/api/v1/files/" + fileId + "/qr-code"))) {

            mvc.perform(request.with(asha))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FILE_NOT_SHARED"));
        }
    }

    @Test
    void afterStoppingTheFileIsPrivateAndCanGetANewLink() throws Exception {
        String oldUrl = urlOf(share("{}"));

        stopSharing().andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/files/" + fileId).with(asha)).andExpect(jsonPath("$.share", nullValue()));
        look(oldUrl).andExpect(status().isNotFound());

        String newUrl = urlOf(share("{}"));
        assertThat(newUrl).isNotEqualTo(oldUrl);
        look(newUrl).andExpect(status().isOk());
    }

    @Test
    void ownersSeeHowOftenPeopleDownloadedTheFile() throws Exception {
        String url = urlOf(share("{}"));
        open(url, "{\"referrer\": \"https://www.instagram.com/p/1\"}");
        open(url, "{}");

        mvc.perform(get("/api/v1/files/" + fileId + "/analytics").with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opens").value(2))
                .andExpect(jsonPath("$.websites[?(@.website == 'instagram.com')].opens")
                        .value(1));
        mvc.perform(get("/api/v1/files/" + fileId).with(asha))
                .andExpect(jsonPath("$.share.openCount").value(2));
    }

    @Test
    void ownersCanSaveAQrCode() throws Exception {
        share("{}");

        mvc.perform(get("/api/v1/files/" + fileId + "/qr-code").with(asha))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
    }

    // Harmful files

    @ParameterizedTest
    @ValueSource(strings = {"game.exe", "invoice.pdf.EXE", "photo.jpg.lnk", "app.apk"})
    void aProgramStaysPrivate(String name) throws Exception {
        fileId = upload(name);

        share("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROGRAM_NOT_SHAREABLE"));

        assertThat(countLinks()).isZero();
        mvc.perform(get("/api/v1/files/" + fileId + "/content").with(asha)).andExpect(status().isOk());
    }

    @Test
    void aSharedFileCannotBecomeAProgram() throws Exception {
        String url = urlOf(share("{}"));

        rename("goa.exe")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROGRAM_NOT_SHAREABLE"));
        look(url).andExpect(jsonPath("$.file.name").value("goa.jpg"));

        stopSharing();
        rename("goa.exe").andExpect(status().isOk());
    }

    @Test
    void aBlockedFileCannotComeBackAsACopy() throws Exception {
        share("{}");
        UUID blockedLink = linkId();
        sharing.block(blockedLink, BlockReason.HARMFUL);
        mvc.perform(delete("/api/v1/files/" + fileId).with(asha));

        // Another account, another name, the same content.
        asha = users.createAndLogIn();
        fileId = upload("b.pdf");
        share("{}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FILE_BLOCKED"));
        assertThat(countLinks()).isZero();

        // The block was a mistake.
        sharing.unblock(blockedLink);
        share("{}").andExpect(status().isCreated());
    }

    // Visitors

    @Test
    void visitorsSeeTheFileBeforeTheDownloadAndNothingCounts() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));

        for (int i = 0; i < 2; i++) {
            look(url)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.kind").value("FILE"))
                    .andExpect(jsonPath("$.hasOpenLimit").value(true))
                    .andExpect(jsonPath("$.file.name").value("goa.jpg"))
                    .andExpect(jsonPath("$.file.contentType").value("image/jpeg"))
                    .andExpect(jsonPath("$.file.sizeBytes").value(content.length()));
        }

        assertThat(countOpens()).isZero();
    }

    @Test
    void visitorsGetTheFile() throws Exception {
        String url = urlOf(share("{}"));

        download(open(url, "{}"))
                .andExpect(status().isOk())
                .andExpect(content().string(content))
                .andExpect(header().longValue("Content-Length", content.length()))
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("goa.jpg")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));

        assertThat(countOpens()).isEqualTo(1);
    }

    /** A name can say a lot, such as "salary-raj.pdf". */
    @Test
    void theNameIsHiddenBehindThePassword() throws Exception {
        String url = urlOf(share("{\"password\": \"goa2026\"}"));

        look(url)
                .andExpect(jsonPath("$.needsPassword").value(true))
                .andExpect(jsonPath("$.file", nullValue()))
                .andExpect(content().string(not(containsString("goa.jpg"))));

        mvc.perform(openRequest(url, "{\"password\": \"wrong\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_SHARE_PASSWORD"));
        mvc.perform(openRequest(url, "{}")).andExpect(status().isForbidden());

        download(open(url, "{\"password\": \"goa2026\"}")).andExpect(content().string(content));
        assertThat(countOpens()).isEqualTo(1);
    }

    /** The connection of a phone often breaks. */
    @Test
    void aBrokenDownloadCanStartAgainAlsoAfterTheLastOpen() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));
        String address = open(url, "{}");

        download(address).andExpect(status().isOk());
        download(address).andExpect(status().isOk());

        assertThat(countOpens()).isEqualTo(1);
        look(url).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_USED_UP"));
    }

    @Test
    void onlyOneOfManyVisitorsGetsTheLastDownload() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));

        List<Integer> answers = IntStream.range(0, 6)
                .parallel()
                .mapToObj(_ -> statusOf(openRequest(url, "{}")))
                .sorted()
                .toList();

        assertThat(answers).containsExactly(200, 410, 410, 410, 410, 410);
    }

    /** Nobody can use the address of a download as a free link to the file. */
    @Test
    void anAddressWorksOnlyTenTimes() throws Exception {
        String address = open(urlOf(share("{}")), "{}");

        for (int i = 0; i < 10; i++) {
            download(address).andExpect(status().isOk());
        }

        download(address).andExpect(status().isTooManyRequests());
    }

    @Test
    void anAddressEndsAfterTenMinutes() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        jdbc.sql("UPDATE shared_file_downloads SET expires_at = now() - interval '1 minute' WHERE shared_item_id = ?")
                .param(linkId())
                .update();

        download(address)
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("DOWNLOAD_ENDED"));
    }

    @Test
    void aWrongKeyGivesNothing() throws Exception {
        download("/api/v1/shared-files/" + UUID.randomUUID())
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("DOWNLOAD_ENDED"));
    }

    @Test
    void weNeverSaveTheKeyItself() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        String key = address.substring(address.lastIndexOf('/') + 1);

        List<String> saved = jdbc.sql("SELECT d::text FROM shared_file_downloads d WHERE shared_item_id = ?")
                .param(linkId())
                .query(String.class)
                .list();

        assertThat(saved).hasSize(1).noneMatch(row -> row.contains(key));
    }

    // Everything that stops a link also stops a download that somebody prepared before.

    @Test
    void turningTheLinkOffStopsAPreparedDownload() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        change("{\"turnedOff\": true}");

        assertClosed(address, 410, "SHARED_ITEM_TURNED_OFF");
    }

    /** Also when this visitor used the last open. */
    @Test
    void theEndDateStopsAPreparedDownload() throws Exception {
        String address = open(urlOf(share("{\"maxOpens\": 1}")), "{}");
        // One minute, because the clock of the database can be a little different from ours.
        jdbc.sql("""
                        UPDATE shared_items
                        SET created_at = now() - interval '1 hour', expires_at = now() - interval '1 minute' WHERE id = ?
                        """).param(linkId()).update();

        assertClosed(address, 410, "SHARED_ITEM_EXPIRED");
    }

    @Test
    void aBlockStopsAPreparedDownload() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        sharing.block(linkId(), BlockReason.HARMFUL);

        assertClosed(address, 410, "SHARED_ITEM_BLOCKED");
    }

    @Test
    void deletingTheLinkStopsAPreparedDownloadAlsoWhenTheFileGetsANewLink() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        stopSharing();
        share("{}");

        assertClosed(address, 404, "SHARED_ITEM_NOT_FOUND");
    }

    @Test
    void deletingTheAccountStopsAPreparedDownload() throws Exception {
        String address = open(urlOf(share("{}")), "{}");
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        assertClosed(address, 410, "SHARED_ITEM_TURNED_OFF");
    }

    // The trash

    @Test
    void theLinkStopsInTheTrashAndWorksAgainAfterARestore() throws Exception {
        String url = urlOf(share("{\"password\": \"goa2026\"}"));
        String address = open(url, "{\"password\": \"goa2026\"}");

        mvc.perform(delete("/api/v1/files/" + fileId).with(asha)).andExpect(status().isNoContent());

        look(url).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
        mvc.perform(openRequest(url, "{\"password\": \"goa2026\"}"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
        assertClosed(address, 410, "SHARED_ITEM_TURNED_OFF");
        // Nobody got the file, so it does not count.
        assertThat(countOpens()).isEqualTo(1);

        mvc.perform(post("/api/v1/files/" + fileId + "/restore").with(asha)).andExpect(status().is2xxSuccessful());

        look(url).andExpect(status().isOk());
        download(open(url, "{\"password\": \"goa2026\"}")).andExpect(content().string(content));
    }

    // Blocked by VeryPlace

    @Test
    void ownersCannotChangeOrDeleteABlockedLinkButKeepTheirFile() throws Exception {
        share("{}");
        sharing.block(linkId(), BlockReason.HARMFUL);

        change("{\"maxOpens\": 5}").andExpect(status().isForbidden());
        stopSharing()
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"));
        share("{}").andExpect(status().isConflict());

        mvc.perform(get("/api/v1/files/" + fileId + "/content").with(asha)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/files/" + fileId).with(asha))
                .andExpect(jsonPath("$.share.status").value("BLOCKED"))
                .andExpect(jsonPath("$.share.blockReason").value("HARMFUL"));
    }

    // When something does not work

    @Test
    void whenFilesAreOffNothingCounts() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));
        storage.switchOff();

        mvc.perform(openRequest(url, "{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FILES_OFF"));

        assertThat(countOpens()).isZero();
    }

    @Test
    void whenTheStorageIsBrokenTheVisitorCanTryAgainWithoutAnotherOpen() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));
        String address = open(url, "{}");

        storage.breakDown();
        download(address).andExpect(status().isInternalServerError());

        storage.reset();
        download(address).andExpect(content().string(content));
    }

    // Limits

    @Test
    void oneNetworkCanOpenOnlySomeFilesInOneHour() throws Exception {
        String url = urlOf(share("{}"));
        useUp(new RateLimit("shared-file-open", 300, Duration.ofHours(1)), visitor);

        mvc.perform(openRequest(url, "{}")).andExpect(status().isTooManyRequests());
        // Looking costs nothing, so the visitor still sees what the link is.
        look(url).andExpect(status().isOk());
        assertThat(countOpens()).isZero();
    }

    @Test
    void filesCountForTheSameLimitAsLinks() throws Exception {
        useUp(new RateLimit("share-hour", 100, Duration.ofHours(1)), asha.id().toString());

        share("{}").andExpect(status().isTooManyRequests());
    }

    // The job

    @Test
    void theJobDeletesOnlyOldKeys() throws Exception {
        String url = urlOf(share("{}"));
        open(url, "{}");
        jdbc.sql("UPDATE shared_file_downloads SET expires_at = now() - interval '1 minute' WHERE shared_item_id = ?")
                .param(linkId())
                .update();
        String address = open(url, "{}");

        sharedFiles.deleteOldKeys();

        assertThat(jdbc.sql("SELECT count(*) FROM shared_file_downloads WHERE shared_item_id = ?")
                        .param(linkId())
                        .query(Integer.class)
                        .single())
                .isEqualTo(1);
        download(address).andExpect(status().isOk());
    }

    private String upload(String name) throws Exception {
        var file = new MockMultipartFile("file", name, "image/jpeg", content.getBytes(StandardCharsets.UTF_8));
        var answer = mvc.perform(multipart("/api/v1/files").file(file).with(asha));

        return JsonPath.read(textOf(answer), "$.id");
    }

    private ResultActions rename(String name) throws Exception {
        return mvc.perform(patch("/api/v1/files/" + fileId)
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"%s\"}".formatted(name)));
    }

    private MockHttpServletRequestBuilder shareRequest(String rules) {
        return post("/api/v1/files/" + fileId + "/share")
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content(rules);
    }

    private ResultActions share(String rules) throws Exception {
        return mvc.perform(shareRequest(rules));
    }

    private MockHttpServletRequestBuilder changeRequest(String changes) {
        return patch("/api/v1/files/" + fileId + "/share")
                .contentType(MediaType.APPLICATION_JSON)
                .content(changes);
    }

    private ResultActions change(String changes) throws Exception {
        return mvc.perform(changeRequest(changes).with(asha));
    }

    private ResultActions stopSharing() throws Exception {
        return mvc.perform(delete("/api/v1/files/" + fileId + "/share").with(asha));
    }

    private ResultActions look(String url) throws Exception {
        return mvc.perform(get(apiAddressOf(url)).with(this::asVisitor));
    }

    private MockHttpServletRequestBuilder openRequest(String url, String body) {
        return post(apiAddressOf(url) + "/opens")
                .with(csrf().asHeader())
                .with(this::asVisitor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    /** Returns the address of the download. */
    private String open(String url, String body) throws Exception {
        return JsonPath.read(textOf(mvc.perform(openRequest(url, body))), "$.file.downloadUrl");
    }

    private ResultActions download(String address) throws Exception {
        return mvc.perform(get(address).with(this::asVisitor));
    }

    private MockHttpServletRequest asVisitor(MockHttpServletRequest request) {
        request.setRemoteAddr(visitor);
        request.addHeader("User-Agent", BROWSER);

        return request;
    }

    private void assertClosed(String address, int status, String code) throws Exception {
        download(address)
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(code));
    }

    private static String apiAddressOf(String url) {
        return "/api/v1/shared-items/" + url.substring(url.indexOf("/s/") + 3);
    }

    private static String urlOf(ResultActions shared) throws Exception {
        return JsonPath.read(textOf(shared), "$.url");
    }

    private UUID linkId() {
        return jdbc.sql("SELECT shared_item_id FROM files WHERE id = ?")
                .param(UUID.fromString(fileId))
                .query(UUID.class)
                .single();
    }

    private int countLinks() {
        return jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                .param(asha.id())
                .query(Integer.class)
                .single();
    }

    private int countOpens() {
        return jdbc.sql("SELECT open_count FROM shared_items WHERE id = ?")
                .param(linkId())
                .query(Integer.class)
                .single();
    }

    private void useUp(RateLimit limit, String who) {
        while (rateLimiter.tryOnce(limit, who)) {
            // Until there are no tries left.
        }
    }

    private String chooseUsername() throws Exception {
        String username = "a" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mvc.perform(patch("/api/v1/accounts/me/username")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\"}".formatted(username)))
                .andExpect(status().isOk());

        return username;
    }

    private int statusOf(MockHttpServletRequestBuilder request) {
        try {
            return mvc.perform(request).andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
