package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.common.TestPictures;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The cover of a collection, its look, and the small pictures of the files in it. */
@AppTest
class CollectionLookTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    @Qualifier("previewMaker")
    Object previews;

    TestUser asha;
    String trip;
    int filesBefore;

    @BeforeEach
    void createCollection() throws Exception {
        storage.reset();
        asha = users.createAndLogIn();
        trip = collections.create(asha, "Trip to Goa");
        filesBefore = storage.size();
    }

    @Test
    void aPictureHasASmallCopyThatIsMadeOnlyOnce() throws Exception {
        String photo = uploadPicture(asha, "beach.png", 1600, 800);

        // One for the file, and one for the small copy.
        assertThat(storage.size()).isEqualTo(filesBefore + 2);

        BufferedImage small = TestPictures.read(bytesOf(show(asha, "/files/" + photo + "/preview")));
        assertThat(small.getWidth()).isEqualTo(720);
        show(asha, "/files/" + photo + "/preview").andExpect(status().isOk());
        assertThat(storage.size()).isEqualTo(filesBefore + 2);

        TestUser stranger = users.createAndLogIn();
        show(stranger, "/files/" + photo + "/preview").andExpect(status().isNotFound());
    }

    @Test
    void aFileFromBeforeGetsItsSmallCopyLater() throws Exception {
        String photo = uploadPicture(asha, "beach.png", 1000, 500);
        String text = collections.uploadFile(asha, "plan.txt");
        jdbc.sql("DELETE FROM file_previews").update();

        show(asha, "/files/" + photo + "/preview").andExpect(status().isOk());
        assertThat(jdbc.sql("SELECT count(*) FROM file_previews WHERE is_ready")
                        .query(Integer.class)
                        .single())
                .isOne();
        show(asha, "/files/" + text + "/preview")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PICTURE_NOT_FOUND"));
    }

    @Test
    void theSmallCopyLeavesTogetherWithItsFile() throws Exception {
        ReflectionTestUtils.invokeMethod(previews, "deleteUnused");
        filesBefore = storage.size();
        String photo = uploadPicture(asha, "beach.png", 1000, 500);
        ReflectionTestUtils.invokeMethod(previews, "deleteUnused");
        assertThat(storage.size()).isEqualTo(filesBefore + 2);

        jdbc.sql("DELETE FROM files WHERE id = ?").param(UUID.fromString(photo)).update();
        ReflectionTestUtils.invokeMethod(previews, "deleteUnused");
        assertThat(storage.size()).isEqualTo(filesBefore + 1);
    }

    @Test
    void visitorsSeeTheLookTheCoverAndTheSmallPictures() throws Exception {
        String photo = uploadPicture(asha, "beach.png", 1000, 500);
        String secret = uploadPicture(asha, "secret.png", 900, 500);
        collections.add(asha, trip, ThingKind.FILE, photo);
        change("{\"look\": \"GALLERY\"}").andExpect(jsonPath("$.look").value("GALLERY"));
        useOwnPicture(Color.BLUE).andExpect(status().isNoContent());

        String key = collections.visit(asha, trip);
        String opened = textOf(mvc.perform(get("/api/v1/shared-collection").header("X-Visit-Key", key))
                .andExpect(jsonPath("$.look").value("GALLERY"))
                .andExpect(jsonPath("$.cover.pattern").value(nullValue())));
        String cover = JsonPath.read(opened, "$.cover.pictureAddress");
        String pictures = JsonPath.read(opened, "$.picturesAddress");

        assertThat(cover).doesNotContain(key);
        mvc.perform(get(cover)).andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mvc.perform(get(pictures + "files/" + photo)).andExpect(status().isOk());
        mvc.perform(get(pictures + "qr-code"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
        mvc.perform(get(pictures + "files/" + secret)).andExpect(status().isNotFound());

        mvc.perform(json(patch("/api/v1/collections/" + trip + "/share").with(asha), "{\"turnedOff\": true}"));
        mvc.perform(get(cover)).andExpect(status().is4xxClientError());
        mvc.perform(get(pictures + "files/" + photo)).andExpect(status().is4xxClientError());
    }

    @Test
    void aCollectionHasOneCoverAtATime() throws Exception {
        useOwnPicture(Color.BLUE);
        collections
                .open(asha, trip)
                .andExpect(jsonPath("$.cover.pictureAddress").value(startsWith("/api/v1/")));

        change("{\"coverPattern\": \"WAVES\"}")
                .andExpect(jsonPath("$.cover.pattern").value("WAVES"))
                .andExpect(jsonPath("$.cover.pictureAddress").value(nullValue()));
        change("{\"name\": \"Goa\"}").andExpect(jsonPath("$.cover.pattern").value("WAVES"));
        change("{\"coverPattern\": null}").andExpect(jsonPath("$.cover").value(nullValue()));
        change("{\"coverPattern\": \"CATS\"}").andExpect(status().isBadRequest());
    }

    /** Everybody with the link sees this before opening it, also a chat app. */
    @Test
    void aChatSeesTheNameAndTheCoverOnlyWhenTheLinkOpensAtOnce() throws Exception {
        useOwnPicture(Color.BLUE);
        collections.visit(asha, trip);

        String cover = JsonPath.read(
                textOf(look().andExpect(jsonPath("$.preview.name").value("Trip to Goa"))), "$.preview.coverAddress");
        mvc.perform(get(cover)).andExpect(status().isOk());

        for (String rule : List.of("{\"password\": \"open sesame\"}", "{\"password\": null, \"maxOpens\": 5}")) {
            mvc.perform(json(patch("/api/v1/collections/" + trip + "/share").with(asha), rule))
                    .andExpect(status().isOk());

            look().andExpect(status().isOk()).andExpect(jsonPath("$.preview").value(nullValue()));
            mvc.perform(get(cover)).andExpect(status().isNotFound());
        }
    }

    @Test
    void anOwnCopyLooksTheSameAndHasItsOwnPicture() throws Exception {
        change("{\"look\": \"GALLERY\"}");
        useOwnPicture(Color.BLUE);
        String key = collections.visit(asha, trip);
        TestUser mia = users.createAndLogIn();

        String saved = textOf(mvc.perform(
                        json(post("/api/v1/saved-copies/from-link").with(mia).header("X-Visit-Key", key), "{}"))
                .andExpect(status().isCreated()));
        String copy = JsonPath.read(saved, "$.id");

        collections.open(mia, copy).andExpect(jsonPath("$.look").value("GALLERY"));
        show(mia, "/collections/" + copy + "/cover").andExpect(status().isOk());

        change("{\"coverPattern\": null}");
        show(mia, "/collections/" + copy + "/cover").andExpect(status().isOk());
    }

    private String uploadPicture(TestUser user, String name, int width, int height) throws Exception {
        var file = new MockMultipartFile("file", name, "image/png", TestPictures.draw("png", width, height, Color.RED));

        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/files").file(file).with(user))
                        .andExpect(status().isCreated())),
                "$.id");
    }

    private ResultActions useOwnPicture(Color color) throws Exception {
        var file = new MockMultipartFile("file", "a.png", "image/png", TestPictures.draw("png", 120, 60, color));

        return mvc.perform(
                multipart("/api/v1/collections/" + trip + "/cover").file(file).with(asha));
    }

    private ResultActions change(String changes) throws Exception {
        return mvc.perform(json(patch("/api/v1/collections/" + trip).with(asha), changes));
    }

    private ResultActions show(TestUser user, String path) throws Exception {
        return mvc.perform(get("/api/v1" + path).with(user));
    }

    private ResultActions look() throws Exception {
        String url = JsonPath.read(textOf(collections.open(asha, trip)), "$.share.url");

        return mvc.perform(get("/api/v1/shared-items" + url.substring(url.lastIndexOf('/'))));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static byte[] bytesOf(ResultActions answer) {
        return answer.andReturn().getResponse().getContentAsByteArray();
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
