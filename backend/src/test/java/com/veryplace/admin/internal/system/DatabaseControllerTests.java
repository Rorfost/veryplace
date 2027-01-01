package com.veryplace.admin.internal.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.admin.TestAdmin;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@AppTest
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
        // PostgreSQL reports new rows a moment later. After the VACUUM, it would count them twice.
        jdbc.sql("""
                        DO $$ BEGIN
                            PERFORM pg_stat_force_next_flush();
                            DELETE FROM banned_usernames;
                            INSERT INTO banned_usernames SELECT 'bad' || n, now() FROM generate_series(1, 500) n;
                        END $$
                        """).update();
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
