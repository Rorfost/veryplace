package com.veryplace.sharing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import com.veryplace.AppTest;
import com.veryplace.common.ApiException;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.internal.analytics.OpenCounts;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@AppTest
class SharingServiceTests {

    private static final String PASSWORD = "blue river";
    private static final String NO_PASSWORD = null;
    private static final String NO_NAME = null;
    private static final Visitor BOT = new Visitor("192.0.2.201", null, Device.UNKNOWN, true);
    private static final Visitor VISITOR = new Visitor("192.0.2.200", null, Device.PHONE, false);
    private static final Supplier<String> CONTENT = () -> "content";
    private static final AccessRules NO_RULES = new AccessRules(null, NO_PASSWORD, null);

    private static final String OPENED = "opened";
    private static final String USED_UP = "SHARED_ITEM_USED_UP";
    private static final String TURNED_OFF = "SHARED_ITEM_TURNED_OFF";
    private static final String EXPIRED = "SHARED_ITEM_EXPIRED";
    private static final String BLOCKED = "SHARED_ITEM_BLOCKED";
    private static final String LOCKED = "SHARED_ITEM_LOCKED";
    private static final String NEW_ACCOUNT_LIMIT = "NEW_ACCOUNT_LIMIT";
    private static final String NOT_FOUND = "SHARED_ITEM_NOT_FOUND";
    private static final String PASSWORD_NEEDED = "SHARE_PASSWORD_NEEDED";
    private static final String WRONG_PASSWORD = "WRONG_SHARE_PASSWORD";
    private static final String TOO_MANY_TRIES = "TOO_MANY_REQUESTS";
    private static final String INVALID_END_DATE = "INVALID_END_DATE";
    private static final String INVALID_OPEN_LIMIT = "INVALID_OPEN_LIMIT";
    private static final String NAME_TAKEN = "SHARE_NAME_TAKEN";
    private static final String USERNAME_NEEDED = "USERNAME_NEEDED";

    @Autowired
    SharingService sharing;

    @Autowired
    OpenCounts openCounts;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    private UUID owner;

    @BeforeEach
    void createOwner() {
        owner = createAccount();
    }

    @Test
    void withoutRulesEveryoneCanOpenItAndEachOpenCounts() {
        var item = share(null, NO_PASSWORD, null);

        for (int i = 0; i < 3; i++) {
            assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
        }

        assertThat(openCountOf(item)).isEqualTo(3);
    }

    @Test
    void refusesAnUnknownItem() {
        assertThat(open(UUID.randomUUID(), NO_PASSWORD)).isEqualTo(NOT_FOUND);
    }

    @Test
    void givesEachItemItsOwnCode() {
        var first = shareAs(owner, NO_NAME);
        var second = shareAs(owner, NO_NAME);

        assertThat(first.path()).matches("/s/[2-9b-z]{8}").isNotEqualTo(second.path());

        assertThat(rowOf(first))
                .containsEntry("kind", "LINK")
                .containsEntry("code", first.path().substring("/s/".length()))
                .containsEntry("name", null);
    }

    // Name

    @Test
    void aNameComesAfterTheUsername() {
        var username = giveUsername(owner);

        var item = shareAs(owner, "my-trip");

        assertThat(item.path()).isEqualTo("/s/" + username + "/my-trip");
        assertThat(rowOf(item)).containsEntry("name", "my-trip").containsKey("code");
    }

    @Test
    void twoUsersCanUseTheSameName() {
        var other = createAccount();
        giveUsername(owner);
        giveUsername(other);

        assertThat(shareAs(owner, "my-trip").path())
                .isNotEqualTo(shareAs(other, "my-trip").path());
    }

    @Test
    void oneUserCannotUseANameTwice() {
        giveUsername(owner);
        shareAs(owner, "my-trip");

        assertRefused(NAME_TAKEN, () -> shareAs(owner, "my-trip"));
    }

    @Test
    void refusesANameThatAnotherTabTakesAtTheSameMoment() {
        giveUsername(owner);
        var item = shareAs(owner, NO_NAME).id();

        var answer = whileItChanges(item, "UPDATE shared_items SET name = 'my-trip' WHERE id = ?", () -> {
            try {
                return shareAs(owner, "my-trip").path();
            } catch (ApiException error) {
                return codeOf(error);
            }
        });

        assertThat(answer).isEqualTo(NAME_TAKEN);
    }

    @Test
    void aNameNeedsAUsername() {
        assertRefused(USERNAME_NEEDED, () -> shareAs(owner, "my-trip"));

        assertThat(shareAs(owner, NO_NAME).path()).startsWith("/s/");
    }

    // End date

    @Test
    void worksUntilTheEndDateAndNotLater() {
        var item = share(Duration.ofHours(1), NO_PASSWORD, null);

        timePasses(item, Duration.ofMinutes(59));
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);

        timePasses(item, Duration.ofMinutes(1));
        assertThat(open(item, NO_PASSWORD)).isEqualTo(EXPIRED);
        assertThat(openCountOf(item)).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"PT61S", "P3651D"})
    void theEndDateCanBeBetweenOneMinuteAndTenYearsAway(Duration lifetime) {
        assertThat(open(share(lifetime, NO_PASSWORD, null), NO_PASSWORD)).isEqualTo(OPENED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"P-1D", "PT0S", "PT59S", "P3654D"})
    void refusesAnEndDateThatIsTooSoonOrTooFarAway(Duration lifetime) {
        assertRefused(INVALID_END_DATE, () -> share(lifetime, NO_PASSWORD, null));
    }

    // Otherwise an old link could suddenly open something else.
    @Test
    void anExpiredItemKeepsItsName() {
        giveUsername(owner);
        var item = shareAs(owner, "my-trip").id();

        jdbc.sql("UPDATE shared_items SET expires_at = created_at + interval '1 hour' WHERE id = ?")
                .param(item)
                .update();
        timePasses(item, Duration.ofDays(1));

        assertThat(open(item, NO_PASSWORD)).isEqualTo(EXPIRED);
        assertRefused(NAME_TAKEN, () -> shareAs(owner, "my-trip"));
    }

    // Password

    @Test
    void opensOnlyWithTheRightPassword() {
        var item = share(null, PASSWORD, null);

        assertThat(open(item, NO_PASSWORD)).isEqualTo(PASSWORD_NEEDED);
        assertThat(open(item, "")).isEqualTo(PASSWORD_NEEDED);
        assertThat(open(item, "Blue river")).isEqualTo(WRONG_PASSWORD);
        assertThat(open(item, PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void aWrongPasswordDoesNotUseUpAnOpen() {
        var item = share(null, PASSWORD, 1);

        open(item, NO_PASSWORD);
        open(item, "wrong");
        assertThat(openCountOf(item)).isZero();

        assertThat(open(item, PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void ignoresAPasswordWhenTheItemHasNone() {
        assertThat(open(share(null, NO_PASSWORD, null), "anything")).isEqualTo(OPENED);
    }

    @Test
    void savesOnlyAHashOfThePassword() {
        var item = share(null, PASSWORD, null);

        assertThat(jdbc.sql("SELECT password_hash FROM shared_items WHERE id = ?")
                        .param(item)
                        .query(String.class)
                        .single())
                .startsWith("{bcrypt}")
                .doesNotContain(PASSWORD);
    }

    // bcrypt cannot use more than 72 bytes, so a longer one is always wrong.
    @Test
    void aVeryLongPasswordIsOnlyWrong() {
        assertThat(open(share(null, PASSWORD, null), "a".repeat(10_000))).isEqualTo(WRONG_PASSWORD);
    }

    // Limits for wrong passwords

    @Test
    void oneVisitorHas10WrongTriesForEachItem() {
        var item = share(null, PASSWORD, null);
        var otherItem = share(null, PASSWORD, null);

        for (int i = 0; i < 10; i++) {
            assertThat(openFrom("192.0.2.1", item, "wrong")).isEqualTo(WRONG_PASSWORD);
        }

        // Also the right one, because otherwise the answer would show that it is right.
        assertThat(openFrom("192.0.2.1", item, "wrong")).isEqualTo(TOO_MANY_TRIES);
        assertThat(openFrom("192.0.2.1", item, PASSWORD)).isEqualTo(TOO_MANY_TRIES);
        assertThat(openCountOf(item)).isZero();

        assertThat(openFrom("192.0.2.2", item, PASSWORD)).isEqualTo(OPENED);
        assertThat(openFrom("192.0.2.1", otherItem, PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void manyVisitorsTogetherHave100WrongTriesForOneItem() {
        var item = share(null, PASSWORD, null);

        try (var visitors = Executors.newFixedThreadPool(6)) {
            var answers = IntStream.range(0, 100)
                    .mapToObj(
                            i -> CompletableFuture.supplyAsync(() -> openFrom("visitor " + i, item, "wrong"), visitors))
                    .toList()
                    .stream()
                    .map(CompletableFuture::join)
                    .toList();

            assertThat(answers).containsOnly(WRONG_PASSWORD);
        }

        assertThat(openFrom("one more visitor", item, PASSWORD)).isEqualTo(TOO_MANY_TRIES);
        assertThat(open(share(null, PASSWORD, null), PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void onlyWrongPasswordsCount() {
        var item = share(null, PASSWORD, null);

        for (int i = 0; i < 15; i++) {
            assertThat(open(item, NO_PASSWORD)).isEqualTo(PASSWORD_NEEDED);
            assertThat(open(item, PASSWORD)).isEqualTo(OPENED);
        }

        assertThat(openCountOf(item)).isEqualTo(15);
    }

    // Limit for opens

    @Test
    void opensOnlyAsOftenAsAllowed() {
        var item = share(null, NO_PASSWORD, 2);

        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
        assertThat(open(item, NO_PASSWORD)).isEqualTo(USED_UP);
        assertThat(openCountOf(item)).isEqualTo(2);
    }

    // The content is read in the same transaction, so a problem there must not use up an open.
    @Test
    void anOpenCountsOnlyTogetherWithTheContent() {
        var item = share(null, NO_PASSWORD, 1);

        assertThatThrownBy(() -> sharing.open(item, NO_PASSWORD, VISITOR, () -> {
                    throw new IllegalStateException("test");
                }))
                .hasMessage("test");

        assertThat(openCountOf(item)).isZero();
        assertThat(countsOf(item)).isEmpty();
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void nobodyReadsTheContentBeforeTheRulesAreChecked() {
        var item = share(null, PASSWORD, 1);
        var hasRead = new AtomicBoolean();

        for (var password : new String[] {NO_PASSWORD, "wrong one"}) {
            assertThatThrownBy(() -> sharing.open(item, password, VISITOR, () -> hasRead.getAndSet(true)))
                    .isInstanceOf(ApiException.class);
        }

        assertThat(hasRead).isFalse();
    }

    @Test
    void onlyOneOfManyPeopleGetsTheLastOpen() {
        var item = share(null, NO_PASSWORD, 1);

        var answers = IntStream.range(0, 8)
                .mapToObj(_ -> CompletableFuture.supplyAsync(() -> open(item, NO_PASSWORD)))
                .toList()
                .stream()
                .map(CompletableFuture::join)
                .toList();

        assertThat(answers).containsOnlyOnce(OPENED).containsOnly(OPENED, USED_UP);
        assertThat(openCountOf(item)).isOne();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 1_000_000})
    void theLimitCanBeBetweenOneAndOneMillion(int maxOpens) {
        assertThat(open(share(null, NO_PASSWORD, maxOpens), NO_PASSWORD)).isEqualTo(OPENED);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1_000_001})
    void refusesALimitThatIsTooSmallOrTooLarge(int maxOpens) {
        assertRefused(INVALID_OPEN_LIMIT, () -> share(null, NO_PASSWORD, maxOpens));
    }

    // Turn off

    @Test
    void theOwnerCanTurnItOffAndOnAgain() {
        var item = share(null, NO_PASSWORD, null);

        turnOff(owner, item);
        assertThat(open(item, NO_PASSWORD)).isEqualTo(TURNED_OFF);

        turnOn(owner, item);
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void turningItOnDoesNotRemoveTheOtherRules() {
        var item = share(null, NO_PASSWORD, 1);
        open(item, NO_PASSWORD);

        turnOff(owner, item);
        turnOn(owner, item);

        assertThat(open(item, NO_PASSWORD)).isEqualTo(USED_UP);
    }

    @Test
    void anotherUserCannotTurnItOffOrOn() {
        var stranger = createAccount();
        var item = share(null, NO_PASSWORD, null);

        assertRefused(NOT_FOUND, () -> turnOff(stranger, item));
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);

        turnOff(owner, item);
        assertRefused(NOT_FOUND, () -> turnOn(stranger, item));
        assertThat(open(item, NO_PASSWORD)).isEqualTo(TURNED_OFF);
    }

    // Before the first open

    @Test
    void lookingSaysWhatAVisitorNeedsAndCountsNothing() {
        assertThat(sharing.look(share(null, NO_PASSWORD, null))).isEqualTo(new OpenRules(null, false, false));
        assertThat(sharing.look(share(null, PASSWORD, null))).isEqualTo(new OpenRules(null, true, false));

        var item = share(null, NO_PASSWORD, 1);

        assertThat(sharing.look(item)).isEqualTo(new OpenRules(null, false, true));
        assertThat(openCountOf(item)).isZero();
    }

    @Test
    void nobodyOpensAnItemBeforeItsDay() {
        var opensAt = Instant.now().plus(Duration.ofDays(2)).truncatedTo(ChronoUnit.MICROS);
        var item = sharing.share(owner, SharedItemKind.LINK, NO_NAME, new AccessRules(opensAt, null, PASSWORD, null))
                .id();

        // Not even that it has a password.
        assertThat(sharing.look(item)).isEqualTo(new OpenRules(opensAt, false, false));
        assertThat(open(item, PASSWORD)).isEqualTo("SHARED_ITEM_NOT_OPEN_YET");

        sharing.change(owner, item, new RuleChanges(null, Optional.empty(), null, null, null, null, null, null));
        assertThat(open(item, PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void anItemOpensBeforeItEnds() {
        var end = Instant.now().plus(Duration.ofDays(2));

        assertRefused(
                "INVALID_OPENING_DATE",
                () -> sharing.share(owner, SharedItemKind.LINK, NO_NAME, new AccessRules(end, end, NO_PASSWORD, null)));
    }

    @Test
    void lookingAtAClosedItemSaysWhy() {
        var item = share(null, PASSWORD, null);
        turnOff(owner, item);

        assertRefused(TURNED_OFF, () -> sharing.look(item));
        assertRefused(NOT_FOUND, () -> sharing.look(UUID.randomUUID()));
    }

    // VeryPlace blocks an item

    @Test
    void theOwnerCannotOpenABlockedItemAgain() {
        var item = share(null, NO_PASSWORD, null);

        sharing.block(item, BlockReason.PHISHING);
        assertThat(open(item, NO_PASSWORD)).isEqualTo(BLOCKED);

        assertRefused(LOCKED, () -> turnOn(owner, item));
        assertThat(open(item, NO_PASSWORD)).isEqualTo(BLOCKED);
        assertThat(openCountOf(item)).isZero();
    }

    @Test
    void anItemThatWasBlockedByMistakeWorksAgain() {
        var item = share(null, NO_PASSWORD, null);

        sharing.block(item, BlockReason.SPAM);
        sharing.unblock(item);

        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
    }

    @Test
    void anItemThatTheOwnerTurnedOffStaysClosedAfterAMistake() {
        var item = share(null, NO_PASSWORD, null);
        turnOff(owner, item);

        sharing.block(item, BlockReason.HARMFUL);
        sharing.unblock(item);

        assertThat(open(item, NO_PASSWORD)).isEqualTo(TURNED_OFF);
    }

    @Test
    void savesWhenAndWhyAnItemIsBlocked() {
        var item = share(null, NO_PASSWORD, null);

        sharing.block(item, BlockReason.SPAM);

        assertThat(jdbc.sql("SELECT block_reason FROM shared_items WHERE id = ? AND blocked_at <= now()")
                        .param(item)
                        .query(String.class)
                        .single())
                .isEqualTo("SPAM");
    }

    @Test
    void cannotBlockAnUnknownItem() {
        assertRefused(NOT_FOUND, () -> sharing.block(UUID.randomUUID(), BlockReason.SPAM));
        assertRefused(NOT_FOUND, () -> sharing.unblock(UUID.randomUUID()));
    }

    // Limits for new items

    @Test
    void aNewAccountCanShare20ThingsOnTheFirstDay() {
        giveUsername(owner);
        shareAs(owner, "my-trip");

        for (int i = 0; i < 19; i++) {
            // Mistakes do not count.
            assertRefused(NAME_TAKEN, () -> shareAs(owner, "my-trip"));
            shareAs(owner, NO_NAME);
        }

        assertRefused(NEW_ACCOUNT_LIMIT, () -> shareAs(owner, NO_NAME));
        assertThat(shareAs(createAccount(), NO_NAME)).isNotNull();

        // One minute more, because the clock of the database can be a little ahead of ours.
        jdbc.sql("UPDATE accounts SET created_at = now() - interval '24 hours 1 minute' WHERE id = ?")
                .param(owner)
                .update();
        assertThat(shareAs(owner, NO_NAME)).isNotNull();
    }

    @Test
    void aNewAccountCannotShareMoreWithManyRequestsAtTheSameMoment() {
        try (var requests = Executors.newFixedThreadPool(6)) {
            IntStream.range(0, 30)
                    .mapToObj(_ -> CompletableFuture.runAsync(() -> shareAs(owner, NO_NAME), requests)
                            .exceptionally(_ -> null))
                    .toList()
                    .forEach(CompletableFuture::join);
        }

        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                        .param(owner)
                        .query(Integer.class)
                        .single())
                .isEqualTo(20);
    }

    @Test
    void oneUserCanShare100TimesInOneHour() {
        for (int i = 0; i < 100; i++) {
            sharing.checkLimits(owner);
        }

        assertRefused(TOO_MANY_TRIES, () -> sharing.checkLimits(owner));
        sharing.checkLimits(createAccount());
    }

    @Test
    void oneUserCanShare500TimesInOneDay() {
        var perDay = new RateLimit("share-day", 500, Duration.ofDays(1));

        for (int i = 0; i < 499; i++) {
            rateLimiter.check(perDay, owner.toString());
        }

        sharing.checkLimits(owner);
        assertRefused(TOO_MANY_TRIES, () -> sharing.checkLimits(owner));
    }

    // The owner deletes the account

    @Test
    void stopsWithTheAccountOfTheOwnerAndWorksAgainAfterARestore() {
        var item = share(null, NO_PASSWORD, null);

        setAccountDeletedAt("now()");
        assertThat(open(item, NO_PASSWORD)).isEqualTo(TURNED_OFF);

        setAccountDeletedAt("NULL");
        assertThat(open(item, NO_PASSWORD)).isEqualTo(OPENED);
    }

    // Several rules together

    // Otherwise people would look for a password that cannot help them.
    @Test
    void aClosedItemDoesNotAskForThePassword() {
        var item = share(Duration.ofHours(1), PASSWORD, null);

        timePasses(item, Duration.ofHours(2));

        assertThat(open(item, NO_PASSWORD)).isEqualTo(EXPIRED);
    }

    @Test
    void closesWithTheEndDateOrTheLimitWhateverComesFirst() {
        var firstTheDate = share(Duration.ofHours(1), NO_PASSWORD, 2);
        open(firstTheDate, NO_PASSWORD);
        timePasses(firstTheDate, Duration.ofHours(1));
        assertThat(open(firstTheDate, NO_PASSWORD)).isEqualTo(EXPIRED);

        var firstTheLimit = share(Duration.ofHours(1), NO_PASSWORD, 1);
        open(firstTheLimit, NO_PASSWORD);
        assertThat(open(firstTheLimit, NO_PASSWORD)).isEqualTo(USED_UP);
    }

    // Numbers for the owner

    @Test
    void countsTheOpensForEachWebsiteAndDevice() {
        var item = share(null, NO_PASSWORD, null);

        visit(item, "instagram.com", Device.PHONE);
        visit(item, "instagram.com", Device.PHONE);
        visit(item, "instagram.com", Device.COMPUTER);
        visit(item, null, Device.PHONE);

        assertThat(countsOf(item))
                .containsExactlyInAnyOrder(" PHONE 1", "instagram.com COMPUTER 1", "instagram.com PHONE 2");
        assertThat(openCountOf(item)).isEqualTo(4);
    }

    // The days of every time zone start at one of these moments. In Nepal, a day starts at 18:15 in UTC.
    @Test
    void theNumbersBelongTo15Minutes() {
        var item = share(null, NO_PASSWORD, null);

        open(item, NO_PASSWORD);

        var startsAt = jdbc.sql("SELECT starts_at FROM open_counts WHERE shared_item_id = ?")
                .param(item)
                .query(Timestamp.class)
                .single()
                .toInstant();
        assertThat(startsAt.getEpochSecond() % (15 * 60)).isZero();
        assertThat(startsAt).isCloseTo(Instant.now(), within(16, ChronoUnit.MINUTES));
    }

    @Test
    void aBotSeesTheContentButDoesNotCount() {
        var item = share(null, NO_PASSWORD, null);

        assertThat(sharing.open(item, NO_PASSWORD, BOT, CONTENT)).isEqualTo("content");

        assertThat(openCountOf(item)).isZero();
        assertThat(countsOf(item)).isEmpty();
    }

    @Test
    void aBotStillNeedsAnOpenItemAndTheRightPassword() {
        var turnedOff = share(null, NO_PASSWORD, null);
        var withPassword = share(null, PASSWORD, null);
        turnOff(owner, turnedOff);

        assertRefused(TURNED_OFF, () -> sharing.open(turnedOff, NO_PASSWORD, BOT, CONTENT));
        assertRefused(WRONG_PASSWORD, () -> sharing.open(withPassword, "wrong one", BOT, CONTENT));
    }

    // Otherwise a visitor could call itself a bot to open the item again and again.
    @Test
    void withALimitABotCountsToo() {
        var item = share(null, NO_PASSWORD, 1);

        sharing.open(item, NO_PASSWORD, BOT, CONTENT);

        assertRefused(USED_UP, () -> sharing.open(item, NO_PASSWORD, BOT, CONTENT));
        assertThat(openCountOf(item)).isOne();
        assertThat(countsOf(item)).containsExactly(" UNKNOWN 1");
    }

    @Test
    void aRefusedVisitorDoesNotCount() {
        var item = share(null, PASSWORD, null);

        open(item, "wrong one");

        assertThat(countsOf(item)).isEmpty();
    }

    // Anyone can send a made-up website, so nobody can fill our database with them.
    @Test
    void savesAtMost20WebsitesForOneItemIn15Minutes() {
        var item = share(null, NO_PASSWORD, null);

        for (int i = 1; i <= 22; i++) {
            visit(item, "website-%d.example".formatted(i), Device.PHONE);
        }

        visit(item, "website-1.example", Device.PHONE);

        assertThat(countsOf(item))
                .hasSize(21)
                .contains("website-1.example PHONE 2", "website-20.example PHONE 1", " PHONE 2");
        assertThat(openCountOf(item)).isEqualTo(23);
    }

    @Test
    void deletesTheNumbersAfterOneYearButKeepsTheTotal() {
        var item = share(null, NO_PASSWORD, null);
        visit(item, "old.example", Device.PHONE);
        jdbc.sql("UPDATE open_counts SET starts_at = starts_at - interval '367 days' WHERE shared_item_id = ?")
                .param(item)
                .update();
        visit(item, "almost-old.example", Device.PHONE);
        jdbc.sql(
                        "UPDATE open_counts SET starts_at = starts_at - interval '365 days' WHERE website = 'almost-old.example'")
                .update();
        visit(item, "new.example", Device.PHONE);

        openCounts.deleteOld();

        assertThat(countsOf(item)).containsExactlyInAnyOrder("almost-old.example PHONE 1", "new.example PHONE 1");
        assertThat(openCountOf(item)).isEqualTo(3);
    }

    @Test
    void deletesTheNumbersTogetherWithTheItem() {
        var item = share(null, NO_PASSWORD, null);
        open(item, NO_PASSWORD);

        sharing.delete(owner, item);

        assertThat(countsOf(item)).isEmpty();
    }

    // Two things at the same moment

    @Test
    void refusesAVisitorWhenTheOwnerTurnsItOffAtTheSameMoment() {
        var item = share(null, NO_PASSWORD, null);

        var answer = whileItChanges(
                item, "UPDATE shared_items SET turned_off_at = now() WHERE id = ?", () -> open(item, NO_PASSWORD));

        assertThat(answer).isEqualTo(TURNED_OFF);
        assertThat(openCountOf(item)).isZero();
    }

    @Test
    void refusesAVisitorWhenVeryPlaceBlocksItAtTheSameMoment() {
        var item = share(null, NO_PASSWORD, null);

        var answer = whileItChanges(
                item,
                "UPDATE shared_items SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?",
                () -> open(item, NO_PASSWORD));

        assertThat(answer).isEqualTo(BLOCKED);
        assertThat(openCountOf(item)).isZero();
    }

    @Test
    void refusesTheOldPasswordWhenItChangesAtTheSameMoment() {
        var item = share(null, PASSWORD, null);

        var answer = whileItChanges(
                item, "UPDATE shared_items SET password_hash = '{bcrypt}new' WHERE id = ?", () -> open(item, PASSWORD));

        assertThat(answer).isEqualTo(WRONG_PASSWORD);
        assertThat(openCountOf(item)).isZero();
    }

    @Test
    void turningItOffKeepsAnOpenFromTheSameMoment() {
        var item = share(null, NO_PASSWORD, null);

        var turnedOff = whileItChanges(item, "UPDATE shared_items SET open_count = open_count + 1 WHERE id = ?", () -> {
            turnOff(owner, item);

            return true;
        });

        assertThat(turnedOff).isTrue();
        assertThat(openCountOf(item)).isOne();
        assertThat(open(item, NO_PASSWORD)).isEqualTo(TURNED_OFF);
    }

    @Test
    void theOwnerCannotHideAnItemWhileVeryPlaceBlocksIt() {
        var block = "UPDATE shared_items SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?";
        var changed = share(null, NO_PASSWORD, null);
        var deleted = share(null, NO_PASSWORD, null);

        assertThat(whileItChanges(changed, block, () -> codeFrom(() -> turnOff(owner, changed))))
                .isEqualTo(LOCKED);
        assertThat(whileItChanges(deleted, block, () -> codeFrom(() -> sharing.delete(owner, deleted))))
                .isEqualTo(LOCKED);

        assertThat(sharing.find(owner, changed).status()).isEqualTo(SharedItemStatus.BLOCKED);
        assertThat(sharing.find(owner, deleted).status()).isEqualTo(SharedItemStatus.BLOCKED);
    }

    @Test
    void refusesANewNameThatAnotherTabTakesAtTheSameMoment() {
        giveUsername(owner);
        var first = share(null, NO_PASSWORD, null);
        var second = share(null, NO_PASSWORD, null);
        var newName = new RuleChanges(Optional.of("my-trip"), null, null, null, null);

        var answer = whileItChanges(
                first,
                "UPDATE shared_items SET name = 'my-trip' WHERE id = ?",
                () -> codeFrom(() -> sharing.change(owner, second, newName)));

        assertThat(answer).isEqualTo(NAME_TAKEN);
    }

    private UUID share(Duration lifetime, String password, Integer maxOpens) {
        var expiresAt = lifetime == null ? null : Instant.now().plus(lifetime);

        return sharing.share(owner, SharedItemKind.LINK, NO_NAME, new AccessRules(expiresAt, password, maxOpens))
                .id();
    }

    private SharedItem shareAs(UUID accountId, String name) {
        return sharing.share(accountId, SharedItemKind.LINK, name, NO_RULES);
    }

    private Map<String, Object> rowOf(SharedItem item) {
        return jdbc.sql("SELECT kind, code, name FROM shared_items WHERE id = ?")
                .param(item.id())
                .query()
                .singleRow();
    }

    private String giveUsername(UUID accountId) {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, accountId)
                .update();

        return username;
    }

    /** Returns {@link #OPENED}, or the code of the error that the visitor gets. */
    private String open(UUID item, String password) {
        return openFrom("192.0.2.200", item, password);
    }

    private String openFrom(String visitorAddress, UUID item, String password) {
        try {
            return sharing.open(item, password, new Visitor(visitorAddress, null, Device.PHONE, false), () -> OPENED);
        } catch (ApiException error) {
            return codeOf(error);
        }
    }

    private void visit(UUID item, String website, Device device) {
        sharing.open(item, NO_PASSWORD, new Visitor("192.0.2.200", website, device, false), CONTENT);
    }

    /** Such as "instagram.com PHONE 2". The website is empty when we do not know it. */
    private List<String> countsOf(UUID item) {
        return jdbc.sql("SELECT concat_ws(' ', website, device, opens) FROM open_counts WHERE shared_item_id = ?")
                .param(item)
                .query(String.class)
                .list();
    }

    private void turnOff(UUID accountId, UUID item) {
        sharing.change(accountId, item, new RuleChanges(null, null, null, null, true));
    }

    private void turnOn(UUID accountId, UUID item) {
        sharing.change(accountId, item, new RuleChanges(null, null, null, null, false));
    }

    /** Returns the code of the error, or nothing when there is none. */
    private static String codeFrom(Runnable action) {
        try {
            action.run();

            return null;
        } catch (ApiException error) {
            return codeOf(error);
        }
    }

    /** Starts the action when the change is made, but not saved yet. So the action still sees the old item. */
    private <T> T whileItChanges(UUID item, String change, Supplier<T> action) {
        var answer = new CompletableFuture<T>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql(change).param(item).update();

            answer.completeAsync(action);
            await().until(this::someoneWaitsForTheDatabase);
        });

        return answer.join();
    }

    private static void assertRefused(String code, ThrowingCallable action) {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(action)
                .satisfies(error -> assertThat(codeOf(error)).isEqualTo(code));
    }

    private static String codeOf(ApiException error) {
        return (String) error.getBody().getProperties().get("code");
    }

    private long openCountOf(UUID item) {
        return jdbc.sql("SELECT open_count FROM shared_items WHERE id = ?")
                .param(item)
                .query(Long.class)
                .single();
    }

    /** Moves the dates of the item into the past. */
    private void timePasses(UUID item, Duration duration) {
        jdbc.sql("""
                        UPDATE shared_items SET
                            created_at = created_at - make_interval(secs => :seconds),
                            expires_at = expires_at - make_interval(secs => :seconds)
                        WHERE id = :id
                        """).param("seconds", duration.toSeconds()).param("id", item).update();
    }

    private void setAccountDeletedAt(String time) {
        jdbc.sql("UPDATE accounts SET deleted_at = %s WHERE id = ?".formatted(time))
                .param(owner)
                .update();
    }

    private UUID createAccount() {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Raj') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();
    }

    private boolean someoneWaitsForTheDatabase() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE wait_event_type = 'Lock')")
                .query(Boolean.class)
                .single();
    }
}
