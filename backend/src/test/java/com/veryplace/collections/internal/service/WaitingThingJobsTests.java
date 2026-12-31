package com.veryplace.collections.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.AppTest;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.internal.persistence.CollectingRules;
import com.veryplace.sharing.AccessRules;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@AppTest
class WaitingThingJobsTests {

    @Autowired
    WaitingThingJobs jobs;

    @Autowired
    CollectingService collecting;

    @Autowired
    CollectionShareService shares;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    private TestUser asha;
    private UUID photos;

    @BeforeEach
    void startFresh() throws Exception {
        jdbc.sql("DELETE FROM notifications").update();
        jdbc.sql("DELETE FROM collection_waiting_things").update();
        jdbc.sql("DELETE FROM job_tries WHERE job = 'send-waiting-things'").update();
        asha = users.createAndLogIn();
        photos = TestCollections.insert(jdbc, asha.id());
        collecting.start(asha.id(), photos, CollectingRules.DEFAULT, null);
    }

    @Test
    void tellsTheOwnerOnceADay() {
        insert(Duration.ofHours(1));
        insert(Duration.ofHours(2));

        jobs.tellOwners();
        insert(Duration.ofMinutes(20));
        jobs.tellOwners();

        assertThat(emails.sentTo(asha.email())).singleElement().satisfies(email -> {
            assertThat(email.paragraphs().getFirst()).isEqualTo("2 things wait in one of your collections.");
            // Our email account keeps a copy of every email, so it has no words of anybody.
            assertThat(email.toString() + email.paragraphs()).doesNotContain("Trip", "Hello", "Ravi");
            assertThat(email.button().address()).endsWith("/collections/" + photos + "/waiting");
        });

        jdbc.sql("UPDATE collection_collecting SET emailed_at = now() - INTERVAL '25 hours' WHERE collection_id = ?")
                .param(photos)
                .update();
        jobs.tellOwners();
        assertThat(emails.sentTo(asha.email())).hasSize(2);
    }

    @Test
    void waitsAMomentAndSaysNothingWithoutNews() {
        insert(Duration.ofMinutes(1));

        jobs.tellOwners();

        assertThat(emails.sentTo(asha.email())).isEmpty();
    }

    /** Two days before the surprise, and only once. */
    @Test
    void remindsTheOwnerOfASurprise() {
        insert(Duration.ofHours(1));
        shares.share(
                asha.id(), photos, null, new AccessRules(Instant.now().plus(Duration.ofDays(3)), null, null, null));
        jobs.tellAboutSurprises();
        assertThat(emails.sentTo(asha.email())).isEmpty();

        jdbc.sql("UPDATE shared_items SET opens_at = opens_at - INTERVAL '30 hours' WHERE content_id = ?")
                .param(photos)
                .update();
        jobs.tellAboutSurprises();
        jobs.tellAboutSurprises();

        assertThat(emails.sentTo(asha.email()))
                .singleElement()
                .satisfies(email -> assertThat(email.paragraphs().getFirst())
                        .isEqualTo("1 person added something. 1 thing waits for you."));
    }

    @Test
    void deletesWhatWaitedForAMonth() {
        insert(Duration.ofDays(31));
        insert(Duration.ofDays(29));

        jobs.deleteOld();

        assertThat(collecting.find(asha.id(), photos).waiting()).isEqualTo(1);
    }

    private void insert(Duration age) {
        jdbc.sql("""
                        INSERT INTO collection_waiting_things
                            (collection_id, kind, text, person_name, key_hash, added_at)
                        VALUES (?, 'NOTE', 'Hello', 'Ravi', '\\x01', ?)
                        """).params(photos, Timestamp.from(Instant.now().minus(age))).update();
    }
}
