package com.veryplace.visits.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.AppTest;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.visits.VisitArea;
import com.veryplace.visits.VisitNumbers;
import com.veryplace.visits.VisitParts.AreaVisits;
import com.veryplace.visits.VisitStatistics;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@AppTest
class VisitControllerTests {

    private static final String FIREFOX =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0";
    private static final String VISIT = """
            {"area": "HOME", "device": "PHONE", "source": "SEARCH"}""";

    private final LocalDate today = LocalDate.now(ZoneOffset.UTC);

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    VisitStatistics statistics;

    @BeforeEach
    void startFresh() {
        jdbc.sql("DELETE FROM visits").update();
    }

    /** Without a login and a CSRF token, so a visit costs the browser only one small request. */
    @Test
    void countsAVisitAndSavesOnlyTotals() throws Exception {
        send(VISIT, FIREFOX).andExpect(status().isNoContent());
        send(VISIT, FIREFOX).andExpect(status().isNoContent());
        insertOld(6, 5);
        insertOld(29, 7);
        insertOld(200, 9);

        assertThat(statistics.count()).isEqualTo(new VisitNumbers(2, 7, 14, 23));
        assertThat(statistics.countOn(today)).isEqualTo(2);
        assertThat(statistics.findParts(today.minusDays(6)).areas())
                .containsExactly(new AreaVisits(VisitArea.APP, 5), new AreaVisits(VisitArea.HOME, 2));
    }

    @Test
    void aProgramThatReadsPagesIsNotAVisitor() throws Exception {
        send(VISIT, "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)")
                .andExpect(status().isNoContent());

        assertThat(statistics.count().all()).isZero();
    }

    /** Nobody can write an own text into our numbers. */
    @Test
    void takesOnlyTheKnownWords() throws Exception {
        send(VISIT.replace("HOME", "/s/private-link"), FIREFOX).andExpect(status().isBadRequest());

        assertThat(statistics.count().all()).isZero();
    }

    private ResultActions send(String visit, String browser) throws Exception {
        return mvc.perform(post("/api/v1/visits")
                .with(request -> {
                    request.setRemoteAddr(visitor);
                    return request;
                })
                .header("User-Agent", browser)
                .contentType(MediaType.APPLICATION_JSON)
                .content(visit));
    }

    private void insertOld(int daysAgo, int count) {
        jdbc.sql("INSERT INTO visits VALUES (?, 'APP', 'COMPUTER', 'DIRECT', ?)")
                .params(today.minusDays(daysAgo), count)
                .update();
    }
}
