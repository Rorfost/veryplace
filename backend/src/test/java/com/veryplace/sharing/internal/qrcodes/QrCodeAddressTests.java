package com.veryplace.sharing.internal.qrcodes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The addresses for the QR codes. How they look, and if a camera can read them, is in QrCodesTests. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class QrCodeAddressTests {

    private static final String LINKS = "/api/v1/links";
    private static final String TEXTS = "/api/v1/texts";

    private TestUser asha;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
    }

    @ParameterizedTest
    @ValueSource(strings = {LINKS, TEXTS})
    void givesAPictureThatOpensTheLink(String address) throws Exception {
        String item = create(asha, address);
        String url = JsonPath.read(item, address.equals(LINKS) ? "$.shortUrl" : "$.url");

        byte[] picture = show(asha, address, item, "?format=PNG")
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(QrCodeReader.read(picture)).isEqualTo(url);
    }

    @ParameterizedTest
    @ValueSource(strings = {LINKS, TEXTS})
    void givesAnSvgWithoutAFormat(String address) throws Exception {
        show(asha, address, create(asha, address), "")
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
    }

    /** A printed QR code must still work after the user changes the name. */
    @ParameterizedTest
    @ValueSource(strings = {LINKS, TEXTS})
    void aNameDoesNotChangeThePicture(String address) throws Exception {
        String item = create(asha, address);
        byte[] before = picture(asha, address, item);

        chooseUsername(asha);

        mvc.perform(patch(address + "/" + id(item))
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"my-trip\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("my-trip"));

        assertThat(picture(asha, address, item)).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource({LINKS + "," + TEXTS, TEXTS + "," + LINKS})
    void refusesTheIdOfAnotherKind(String address, String otherAddress) throws Exception {
        show(asha, address, create(asha, otherAddress), "").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {LINKS, TEXTS})
    void nobodyElseGetsThePicture(String address) throws Exception {
        String item = create(asha, address);

        show(users.createAndLogIn(), address, item, "")
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_NOT_FOUND"));
    }

    @Test
    void refusesAnUnknownFormat() throws Exception {
        show(asha, LINKS, create(asha, LINKS), "?format=GIF")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private String create(TestUser user, String address) throws Exception {
        String own = address.equals(LINKS) ? "\"targetUrl\": \"https://example.com\"" : "\"content\": \"Hello\"";

        return mvc.perform(post(address)
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + own + "}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private void chooseUsername(TestUser user) throws Exception {
        var username = "a" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mvc.perform(patch("/api/v1/accounts/me/username")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\"}".formatted(username)))
                .andExpect(status().isOk());
    }

    private byte[] picture(TestUser user, String address, String item) throws Exception {
        return show(user, address, item, "?format=PNG")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
    }

    private ResultActions show(TestUser user, String address, String item, String query) throws Exception {
        return mvc.perform(get(address + "/" + id(item) + "/qr-code" + query).with(user));
    }

    private static String id(String item) {
        return JsonPath.read(item, "$.id");
    }
}
