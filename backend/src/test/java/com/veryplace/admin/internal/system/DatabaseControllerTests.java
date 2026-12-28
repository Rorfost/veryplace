package com.veryplace.admin.internal.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class DatabaseControllerTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestAdmin admins;

    TestUser admin;

    @BeforeEach
    void openArea() throws Exception {
        admin = admins.createAndOpenArea();
    }

    @Test
    void showsEveryTableWithTheLargestFirst() throws Exception {
        DocumentContext database = readDatabase();
        List<Integer> sizes = database.read("$.tables[*].bytes");
        List<String> ourTables = jdbc.sql(
                        "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'")
                .query(String.class)
                .list();

        assertThat(database.<List<String>>read("$.tables[*].name"))
                .containsExactlyInAnyOrderElementsOf(ourTables)
                .contains("accounts", "files", "daily_numbers")
                .noneMatch(name -> name.startsWith("pg_"));
        assertThat(sizes).isSortedAccordingTo(Comparator.reverseOrder()).allMatch(bytes -> bytes > 0);
        assertThat(database.<Integer>read("$.usedBytes"))
                .isGreaterThan(sizes.stream().mapToInt(Integer::intValue).sum());
        assertThat(database.<Integer>read("$.maxBytes")).isEqualTo(950 * 1024 * 1024);
    }

    @Test
    void knowsAboutHowManyRowsThereAre() throws Exception {
        jdbc.sql("DELETE FROM banned_usernames").update();
        jdbc.sql("INSERT INTO banned_usernames SELECT 'bad' || n, now() FROM generate_series(1, 500) n")
                .update();
        // PostgreSQL does this by itself, but only now and then.
        jdbc.sql("VACUUM ANALYZE banned_usernames").update();

        List<Integer> rows = readDatabase().read("$.tables[?(@.name == 'banned_usernames')].rows");

        assertThat(rows).containsExactly(500);
    }

    private DocumentContext readDatabase() throws Exception {
        return JsonPath.parse(mvc.perform(get("/api/v1/admin/database").with(admin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }
}
