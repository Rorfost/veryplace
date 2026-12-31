package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.Things;
import com.veryplace.common.TestPictures;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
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
import org.springframework.transaction.support.TransactionOperations;

@AppTest
class NotePictureTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    List<Things> things;

    @Autowired
    TransactionOperations transactions;

    @Autowired
    @Qualifier("unusedPictures")
    Object unusedPictures;

    TestUser asha;
    String note;
    int version;

    @BeforeEach
    void createNote() throws Exception {
        storage.reset();
        asha = users.createAndLogIn();
        note = JsonPath.read(
                textOf(mvc.perform(json(post("/api/v1/notes").with(asha), "{\"title\": \"Trip\"}"))), "$.id");
        version = 1;
    }

    @Test
    void aPictureIsInTheNoteAndNotInTheListOfFiles() throws Exception {
        String picture = upload(TestPictures.draw("png", 600, 300, Color.BLUE));
        write(picture);

        byte[] shown = mvc.perform(get("/api/v1/notes/%s/pictures/%s".formatted(note, picture))
                        .with(asha))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(ImageIO.read(new ByteArrayInputStream(shown)).getWidth()).isEqualTo(600);

        mvc.perform(get("/api/v1/files").with(asha)).andExpect(jsonPath("$.items", empty()));
        mvc.perform(get("/api/v1/file-storage").with(asha))
                .andExpect(jsonPath("$.usedBytes").value(shown.length));
    }

    @Test
    void refusesWhatIsNoPicture() throws Exception {
        mvc.perform(multipart("/api/v1/notes/%s/pictures".formatted(note))
                        .file(new MockMultipartFile("file", "a.png", "image/png", "<svg/>".getBytes()))
                        .with(asha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PICTURE"));
    }

    @Test
    void aVisitorSeesOnlyThePicturesThatAreInTheTextNow() throws Exception {
        String picture = upload(TestPictures.draw("png", 64, 64, Color.BLUE));
        String removed = upload(TestPictures.draw("png", 32, 32, Color.RED));
        write(picture);

        String url = JsonPath.read(
                textOf(mvc.perform(
                        json(post("/api/v1/notes/%s/share".formatted(note)).with(asha), "{}"))),
                "$.url");
        String code = url.substring(url.lastIndexOf('/') + 1);
        String address = JsonPath.read(
                textOf(mvc.perform(json(
                        post("/api/v1/shared-items/%s/opens".formatted(code)).with(csrf().asHeader()), "{}"))),
                "$.note.picturesAddress");

        mvc.perform(get(address + picture)).andExpect(status().isOk());
        mvc.perform(get(address + removed)).andExpect(status().isNotFound());

        mvc.perform(json(patch("/api/v1/notes/%s/share".formatted(note)).with(asha), "{\"turnedOff\": true}"))
                .andExpect(status().isOk());
        mvc.perform(get(address + picture)).andExpect(status().is4xxClientError());
    }

    @Test
    void aCopyHasItsOwnPictures() throws Exception {
        String picture = upload(TestPictures.draw("png", 64, 64, Color.BLUE));
        write(picture);
        TestUser mia = users.createAndLogIn();

        UUID copy = transactions.execute(_ -> things.stream()
                .filter(module -> module.kind() == ThingKind.NOTE)
                .findFirst()
                .orElseThrow()
                .save(asha.id(), List.of(UUID.fromString(note)), mia.id())
                .get(UUID.fromString(note)));
        String text = textOf(mvc.perform(get("/api/v1/notes/" + copy).with(mia)));
        String ownPicture = JsonPath.read(text, "$.content.content[0].attrs.pictureId");

        assertThat(ownPicture).isNotEqualTo(picture);

        // It stays when the first note is gone.
        jdbc.sql("DELETE FROM notes WHERE id = ?").param(UUID.fromString(note)).update();
        mvc.perform(get("/api/v1/notes/%s/pictures/%s".formatted(copy, ownPicture))
                        .with(mia))
                .andExpect(status().isOk());
    }

    @Test
    void onlyUnusedPicturesLeaveTheStorage() throws Exception {
        String inTheText = upload(TestPictures.draw("png", 64, 64, Color.BLUE));
        String inAnOldText = upload(TestPictures.draw("png", 48, 48, Color.GREEN));
        String unused = upload(TestPictures.draw("png", 32, 32, Color.RED));

        write(inAnOldText);
        jdbc.sql("UPDATE notes SET created_at = now() - INTERVAL '1 day' WHERE id = ?")
                .param(UUID.fromString(note))
                .update();
        write(inTheText);
        jdbc.sql("UPDATE files SET created_at = now() - INTERVAL '2 days' WHERE account_id = ?")
                .param(asha.id())
                .update();

        ReflectionTestUtils.invokeMethod(unusedPictures, "deleteUnused");

        assertThat(jdbc.sql("SELECT id::TEXT FROM files WHERE account_id = ? AND deleted_at IS NULL")
                        .param(asha.id())
                        .query(String.class)
                        .list())
                .containsExactlyInAnyOrder(inTheText, inAnOldText)
                .doesNotContain(unused);
    }

    private String upload(byte[] picture) throws Exception {
        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/notes/%s/pictures".formatted(note))
                                .file(new MockMultipartFile("file", "a.png", "image/png", picture))
                                .with(asha))
                        .andExpect(status().isCreated())),
                "$.pictureId");
    }

    private void write(String picture) throws Exception {
        String content = """
                {"version": %d, "content": {"type": "doc", "content": [
                    {"type": "picture", "attrs": {
                        "pictureId": "%s", "width": 64, "height": 64, "src": "https://example.com/a.png"}}]}}
                """.formatted(version, picture);

        version = JsonPath.read(
                textOf(mvc.perform(json(
                                patch("/api/v1/notes/%s/text".formatted(note)).with(asha), content))
                        .andExpect(status().isOk())),
                "$.version");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
