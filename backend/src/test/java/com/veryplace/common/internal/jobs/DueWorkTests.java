package com.veryplace.common.internal.jobs;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.DueWork;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class DueWorkTests {

    // A new job for each test, because these tests really save their tries.
    private final String job = "test " + UUID.randomUUID();
    private final List<UUID> done = new CopyOnWriteArrayList<>();

    @Autowired
    DueWork dueWork;

    @Autowired
    JobTries tries;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ThreadPoolTaskScheduler scheduler;

    @Test
    void doesEverythingInOrderAndForgetsIt() {
        List<UUID> ids = newIds(3);

        dueWork.run(job, ids, done::add);

        assertThat(done).containsExactlyElementsOf(ids);
        assertThat(countRows()).isZero();
    }

    @Test
    void anErrorDoesNotStopTheOthers() {
        List<UUID> ids = newIds(3);

        dueWork.run(job, ids, failFor(List.of(ids.getFirst())));

        assertThat(done).containsExactly(ids.get(1), ids.get(2));
    }

    @Test
    void waitsLongerAfterEveryError() {
        List<UUID> ids = newIds(1);
        List<Integer> minutes = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            dueWork.run(job, ids, failFor(ids));
            minutes.add(minutesToWait());

            // Still has to wait, so this does nothing.
            dueWork.run(job, ids, done::add);
            endTheWait();
        }

        assertThat(done).isEmpty();
        assertThat(minutes).containsExactly(5, 15, 60, 6 * 60, 24 * 60, 24 * 60);

        dueWork.run(job, ids, done::add);

        assertThat(done).isEqualTo(ids);
        assertThat(countRows()).isZero();
    }

    /** The team hears only about a problem that does not end by itself. */
    @Test
    void theThirdErrorIsNewsForTheTeam() {
        jdbc.sql("DELETE FROM job_tries").update();
        List<UUID> ids = newIds(1);
        List<Boolean> isNews = new ArrayList<>();

        for (int i = 0; i < 3; i++) {
            endTheWait();
            dueWork.run(job, ids, failFor(ids));
            isNews.add(tries.somethingFailsAgainAndAgain());
        }

        assertThat(isNews).containsExactly(false, false, true);
    }

    /** Otherwise 500 files would each wait for a storage service that does not answer. */
    @Test
    void stopsWhenEverythingFails() {
        List<UUID> ids = newIds(20);
        List<UUID> tried = new ArrayList<>();

        dueWork.run(job, ids, id -> {
            tried.add(id);
            throw new IllegalStateException("Expected by the test");
        });

        assertThat(tried).isEqualTo(ids.subList(0, 5));
    }

    /** One broken thing here and there is not a reason to stop. */
    @Test
    void goesOnWhenOnlySomeThingsFail() {
        List<UUID> ids = newIds(20);
        List<UUID> broken = IntStream.range(0, 20)
                .filter(i -> i % 2 == 0)
                .mapToObj(ids::get)
                .toList();

        dueWork.run(job, ids, failFor(broken));

        assertThat(done).hasSize(10).doesNotContainAnyElementsOf(broken);
    }

    /** The things in front that never work must not block all others for ever. */
    @Test
    void theRestGetsItsTurnInTheNextRun() {
        List<UUID> ids = newIds(8);
        List<UUID> broken = ids.subList(0, 5);

        dueWork.run(job, ids, failFor(broken));
        assertThat(done).isEmpty();

        dueWork.run(job, ids, failFor(broken));
        assertThat(done).isEqualTo(ids.subList(5, 8));
    }

    @Test
    void twoCopiesNeverDoTheSameThing() {
        List<UUID> ids = newIds(1);
        CyclicBarrier start = new CyclicBarrier(6);

        // All of them wait for each other, so each one needs its own thread, also on a small computer.
        List<CompletableFuture<Void>> copies = Stream.generate(() -> CompletableFuture.runAsync(
                        () -> {
                            waitFor(start);
                            dueWork.run(job, ids, this::doSlowly);
                        },
                        Thread::startVirtualThread))
                .limit(6)
                .toList();
        copies.forEach(CompletableFuture::join);

        assertThat(done).isEqualTo(ids);
    }

    @Test
    void afterACrashTheThingComesBack() {
        List<UUID> ids = newIds(1);

        // The other copy took it, and then it stopped.
        assertThat(tries.take(job, ids.getFirst())).contains(1);

        dueWork.run(job, ids, done::add);
        assertThat(done).isEmpty();

        endTheWait();
        dueWork.run(job, ids, done::add);
        assertThat(done).isEqualTo(ids);
    }

    @Test
    void differentJobsDoNotDisturbEachOther() {
        List<UUID> ids = newIds(1);
        dueWork.run(job, ids, failFor(ids));

        dueWork.run(job + " two", ids, done::add);

        assertThat(done).isEqualTo(ids);
    }

    @Test
    void warnsLouderWhenItNeverWorks(CapturedOutput output) {
        List<UUID> ids = newIds(1);

        for (int i = 0; i < 4; i++) {
            dueWork.run(job, ids, failFor(ids));
            endTheWait();
        }

        assertThat(output).doesNotContain("Job " + job + " failed again");

        dueWork.run(job, ids, failFor(ids));

        assertThat(output).contains("Job " + job + " failed again, id=" + ids.getFirst() + ", try=5");
    }

    @Test
    void forgetsOldTries() {
        List<UUID> ids = newIds(2);
        ids.forEach(id -> tries.take(job, id));
        jdbc.sql("UPDATE job_tries SET next_try_at = now() - INTERVAL '8 days' WHERE item_id = ?")
                .param(ids.getFirst())
                .update();

        tries.deleteOld();

        assertThat(countRows()).isEqualTo(1);
    }

    @Test
    void severalJobsRunAtTheSameTime() {
        assertThat(scheduler.getScheduledThreadPoolExecutor().getCorePoolSize()).isEqualTo(4);
    }

    private static List<UUID> newIds(int count) {
        return Stream.generate(UUID::randomUUID).limit(count).toList();
    }

    private Consumer<UUID> failFor(List<UUID> broken) {
        return id -> {
            if (broken.contains(id)) {
                throw new IllegalStateException("Expected by the test");
            }

            done.add(id);
        };
    }

    private void doSlowly(UUID id) {
        try {
            TimeUnit.MILLISECONDS.sleep(500);
        } catch (InterruptedException exception) {
            throw new IllegalStateException(exception);
        }

        done.add(id);
    }

    private static void waitFor(CyclicBarrier start) {
        try {
            start.await(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private int minutesToWait() {
        return jdbc.sql("SELECT round(extract(EPOCH FROM next_try_at - now()) / 60) FROM job_tries WHERE job = ?")
                .param(job)
                .query(Integer.class)
                .single();
    }

    private void endTheWait() {
        jdbc.sql("UPDATE job_tries SET next_try_at = now() WHERE job = ?")
                .param(job)
                .update();
    }

    private int countRows() {
        return jdbc.sql("SELECT count(*) FROM job_tries WHERE job = ?")
                .param(job)
                .query(Integer.class)
                .single();
    }
}
