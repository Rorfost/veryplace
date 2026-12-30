package com.veryplace.bookmarks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.bookmarks.internal.website.WebsiteVisitor;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Bookmarks from the file of a browser. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class BookmarkImportTests {

    private static final String ADDRESS = "/api/v1/bookmarks";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    /** An import must never open the websites. */
    @MockitoBean
    WebsiteVisitor visitor;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @Test
    void savesEverythingInTheOrderOfTheFile() throws Exception {
        String answer = mvc.perform(post(ADDRESS + "/import")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookmarks": [
                                    {"url": "https://trains.example", "title": "Trains"},
                                    {"url": "javascript:alert(1)", "title": "A small program"},
                                    {"url": "https://food.example/goa", "title": "Food", "description": "Best fish"},
                                    {"url": "https://trains.example/", "title": "The same again"},
                                    {"url": "https://no-title.example"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmarkIds.length()").value(5))
                .andExpect(jsonPath("$.bookmarkIds[1]").value(nullValue()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> ids = JsonPath.read(answer, "$.bookmarkIds");
        assertThat(ids.get(0)).isEqualTo(ids.get(3));

        mvc.perform(get(ADDRESS).with(asha))
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].title").value("Trains"))
                .andExpect(jsonPath("$.items[1].description").value("Best fish"))
                .andExpect(jsonPath("$.items[2].url").value("https://no-title.example/"));
        verify(visitor, never()).visit(any());
    }

    @Test
    void anOwnBookmarkStaysAsItIs() throws Exception {
        send(asha, "/import", "{\"bookmarks\": [{\"url\": \"trains.example\", \"title\": \"My trains\"}]}");

        send(asha, "/import/check", "{\"urls\": [\"https://trains.example\", \"about:blank\", \"food.example\"]}")
                .andExpect(jsonPath("$.known[0]").value(true))
                .andExpect(jsonPath("$.known[1]").value(false))
                .andExpect(jsonPath("$.known[2]").value(false));
        send(asha, "/import", "{\"bookmarks\": [{\"url\": \"trains.example\", \"title\": \"Other\"}]}");

        mvc.perform(get(ADDRESS).with(asha))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("My trains"));

        TestUser ravi = users.createAndLogIn();
        send(ravi, "/import/check", "{\"urls\": [\"https://trains.example\"]}")
                .andExpect(jsonPath("$.known[0]").value(false));
    }

    private ResultActions send(TestUser user, String path, String body) throws Exception {
        return mvc.perform(post(ADDRESS + path)
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }
}
