package com.veryplace.sharing.internal.links;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.Device;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

/** The numbers that the owner of a link sees. How they are counted is in SharingServiceTests. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class LinkAnalyticsTests {

    private static final String UNKNOWN = "";

    private final Instant now = Instant.now();

    private TestUser asha;
    private UUID link;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    LinkService links;

    @Autowired
    SharingService sharing;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void createALink() throws Exception {
        asha = users.createAndLogIn();
        link = links.create(asha.id(), new CreateLinkRequest("https://example.com", null, null, null, null))
                .id();
    }

    @Test
    void showsWhatVisitorsJustDid() throws Exception {
        sharing.open(link, null, new Visitor("192.0.2.1", "instagram.com", Device.PHONE, false), () -> "website");
        sharing.open(link, null, new Visitor("192.0.2.1", null, Device.PHONE, false), () -> "website");

        show("").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.opens").value(2))
                .andExpect(jsonPath("$.days[29].opens").value(2))
                .andExpect(jsonPath("$.websites", hasSize(2)))
                .andExpect(jsonPath("$.devices", hasSize(1)))
                .andExpect(jsonPath("$.devices[0].device").value("PHONE"))
                .andExpect(jsonPath("$.devices[0].opens").value(2));
    }

    @Test
    void aNewLinkHasOnlyZeros() throws Exception {
        show("").andExpect(jsonPath("$.opens").value(0))
                .andExpect(jsonPath("$.days", hasSize(30)))
                .andExpect(jsonPath("$.days[*].opens", everyItem(is(0))))
                .andExpect(jsonPath("$.websites", empty()))
                .andExpect(jsonPath("$.devices", empty()));
    }

    // Days

    @ParameterizedTest
    @ValueSource(ints = {1, 7, 90, 365})
    void showsEveryDayAndTheLastOneIsToday(int days) throws Exception {
        var today = LocalDate.ofInstant(now, ZoneId.of("UTC"));

        show("?days=" + days)
                .andExpect(jsonPath("$.days", hasSize(days)))
                .andExpect(jsonPath("$.days[0].date")
                        .value(today.minusDays(days - 1).toString()))
                .andExpect(jsonPath("$.days[%d].date".formatted(days - 1)).value(today.toString()));
    }

    @Test
    void countsOnlyTheDaysThatTheOwnerAsksFor() throws Exception {
        saveOpens(daysAgo(0), "a.example", Device.PHONE, 3);
        saveOpens(daysAgo(6), "b.example", Device.TABLET, 2);
        saveOpens(daysAgo(7), "c.example", Device.COMPUTER, 100);

        show("?days=7")
                .andExpect(jsonPath("$.opens").value(5))
                .andExpect(jsonPath("$.days[*].opens", contains(2, 0, 0, 0, 0, 0, 3)))
                .andExpect(jsonPath("$.websites[*].website", contains("a.example", "b.example")))
                .andExpect(jsonPath("$.devices[*].device", contains("PHONE", "TABLET")));

        show("?days=30").andExpect(jsonPath("$.opens").value(105));
    }

    // Chrome still sends the old name "Asia/Calcutta" for India.
    @ParameterizedTest
    @ValueSource(
            strings = {
                "Asia/Kolkata",
                "Asia/Calcutta",
                "Asia/Kathmandu",
                "America/New_York",
                "Pacific/Kiritimati",
                "UTC"
            })
    void aDayStartsAtMidnightOfTheOwner(String timeZone) throws Exception {
        var zone = ZoneId.of(timeZone);
        var today = LocalDate.ofInstant(now, zone);
        var midnight = today.atStartOfDay(zone).toInstant();
        saveOpens(midnight, UNKNOWN, Device.PHONE, 1);
        saveOpens(midnight.minus(Duration.ofMinutes(15)), UNKNOWN, Device.PHONE, 5);

        show("?timeZone=" + timeZone)
                .andExpect(opensOn(today, 1))
                .andExpect(opensOn(today.minusDays(1), 5))
                .andExpect(jsonPath("$.opens").value(6));
    }

    // Websites and devices

    @Test
    void showsThe10WebsitesWithTheMostOpens() throws Exception {
        for (int i = 1; i <= 11; i++) {
            saveOpens(daysAgo(i % 3), "website-%02d.example".formatted(i), Device.PHONE, i);
        }

        saveOpens(daysAgo(1), UNKNOWN, Device.PHONE, 50);
        // Another day belongs to the same website.
        saveOpens(daysAgo(5), "website-03.example", Device.COMPUTER, 40);

        show("").andExpect(jsonPath("$.websites", hasSize(10)))
                .andExpect(jsonPath("$.websites[0].website").value((String) null))
                .andExpect(jsonPath("$.websites[0].opens").value(50))
                .andExpect(jsonPath("$.websites[1].website").value("website-03.example"))
                .andExpect(jsonPath("$.websites[1].opens").value(43))
                .andExpect(jsonPath("$.websites[2].website").value("website-11.example"))
                .andExpect(jsonPath("$.websites[9].website").value("website-04.example"))
                // The total has all of them.
                .andExpect(jsonPath("$.opens").value(66 + 50 + 40));
    }

    @Test
    void theDeviceWithTheMostOpensIsFirst() throws Exception {
        saveOpens(daysAgo(0), UNKNOWN, Device.PHONE, 2);
        saveOpens(daysAgo(1), UNKNOWN, Device.COMPUTER, 3);
        saveOpens(daysAgo(2), UNKNOWN, Device.COMPUTER, 4);

        show("").andExpect(jsonPath("$.devices[*].device", contains("COMPUTER", "PHONE")))
                .andExpect(jsonPath("$.devices[*].opens", contains(7, 2)));
    }

    // Who can see it

    @Test
    void theOwnerStillSeesTheNumbersOfAClosedLink() throws Exception {
        saveOpens(daysAgo(0), UNKNOWN, Device.PHONE, 2);
        sharing.block(link, BlockReason.SPAM);

        show("").andExpect(jsonPath("$.opens").value(2));
    }

    @Test
    void nobodyElseCanSeeTheNumbers() throws Exception {
        saveOpens(daysAgo(0), UNKNOWN, Device.PHONE, 2);
        asha = users.createAndLogIn();

        show("").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_NOT_FOUND"))
                .andExpect(jsonPath("$.opens").doesNotExist());
    }

    @Test
    void theNumbersOfAnotherLinkAreNotInside() throws Exception {
        saveOpens(daysAgo(0), "a.example", Device.PHONE, 2);
        createALink();

        show("").andExpect(jsonPath("$.opens").value(0)).andExpect(jsonPath("$.websites", empty()));
    }

    // Wrong questions

    @ParameterizedTest
    @CsvSource({"days, 0", "days, 366", "days, -7", "days, week", "timeZone, Mars/Base", "timeZone, India"})
    void refusesAWrongValue(String field, String value) throws Exception {
        show("?" + field + "=" + value)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    private ResultActions show(String question) throws Exception {
        return mvc.perform(
                get("/api/v1/links/" + link + "/analytics" + question).with(asha));
    }

    private static ResultMatcher opensOn(LocalDate date, int opens) {
        return jsonPath("$.days[?(@.date == '%s')].opens".formatted(date), contains(opens));
    }

    private Instant daysAgo(int days) {
        return LocalDate.ofInstant(now, ZoneId.of("UTC"))
                .minusDays(days)
                .atStartOfDay(ZoneId.of("UTC"))
                .toInstant();
    }

    private void saveOpens(Instant startsAt, String website, Device device, int opens) {
        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (?, ?, ?, ?, ?)
                        """)
                .params(link, Timestamp.from(startsAt), website, device.name(), opens)
                .update();
    }
}
