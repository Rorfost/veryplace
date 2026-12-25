package com.veryplace.sharing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.ApiException;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class SharingServiceTests {

    private static final String PASSWORD = "blue river";
    private static final String NO_PASSWORD = null;
    private static final String NO_NAME = null;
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
        assertThat(sharing.look(share(null, NO_PASSWORD, null))).isEqualTo(new OpenRules(false, false));
        assertThat(sharing.look(share(null, PASSWORD, null))).isEqualTo(new OpenRules(true, false));

        var item = share(null, NO_PASSWORD, 1);

        assertThat(sharing.look(item)).isEqualTo(new OpenRules(false, true));
        assertThat(openCountOf(item)).isZero();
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
            sharing.open(item, password, visitorAddress);

            return OPENED;
        } catch (ApiException error) {
            return codeOf(error);
        }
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
