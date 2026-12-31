package com.veryplace.common.internal.jobs;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import com.veryplace.AppTest;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.BackgroundJobState;
import com.veryplace.common.BackgroundJobState.Status;
import com.veryplace.common.DueWork;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.test.util.ReflectionTestUtils;

@AppTest
@ExtendWith(OutputCaptureExtension.class)
class BackgroundJobsTests {

    private static final String JOB = "test-job";

    @Autowired
    DefaultBackgroundJobs realJobs;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    @Autowired
    TaskScheduler scheduler;

    @Autowired
    JobRuns runs;

    @Autowired
    JobTries tries;

    @Autowired
    DueWork dueWork;

    @Autowired
    JdbcClient jdbc;

    final TestJob testJob = new TestJob();
    DefaultBackgroundJobs jobs;

    @BeforeEach
    void startFresh() {
        jdbc.sql("DELETE FROM job_runs WHERE job = ?").param(JOB).update();
        jdbc.sql("DELETE FROM job_tries WHERE job = ?").param(JOB).update();

        jobs = createWith(testJob);
    }

    // All jobs of the app

    /**
     * When you add a job here, also give it a text in "features/admin/system/job-texts.ts" of the website. Otherwise
     * the admin sees only its name.
     */
    @Test
    void findsEveryJob() {
        assertThat(realJobs.findAll())
                .extracting(BackgroundJobState::name)
                .containsExactly(
                        "answer-reports",
                        "check-space",
                        "delete-failed-uploads",
                        "delete-old-accounts",
                        "delete-old-admin-history",
                        "delete-old-bookmarks",
                        "delete-old-collection-history",
                        "delete-old-collections",
                        "delete-old-downloads",
                        "delete-old-email-changes",
                        "delete-old-feedback",
                        "delete-old-files",
                        "delete-old-guest-items",
                        "delete-old-invitations",
                        "delete-old-limits",
                        "delete-old-note-versions",
                        "delete-old-notes",
                        "delete-old-notifications",
                        "delete-old-opens",
                        "delete-old-reports",
                        "delete-old-screenshots",
                        "delete-old-secrets",
                        "delete-old-security-history",
                        "delete-old-tasks",
                        "delete-old-tries",
                        "delete-old-visits",
                        "delete-old-votes",
                        "delete-old-waiting-things",
                        "delete-old-website-checks",
                        "delete-old-work",
                        "delete-unused-photos",
                        "delete-unused-pictures",
                        "delete-unused-previews",
                        "empty-expired-secrets",
                        "end-votes",
                        "handle-failed-events",
                        "save-daily-numbers",
                        "send-finished-work",
                        "send-given-work",
                        "send-surprises",
                        "send-task-reminders",
                        "send-vote-reminders",
                        "send-vote-results",
                        "send-waiting-things",
                        "send-work-reminders",
                        "tell-followers",
                        "tell-the-team");
    }

    @Test
    void everyJobRunsAutomatically() {
        // Spring plans some tasks of its own too, such as the one for old sessions.
        List<FixedDelayTask> planned = scheduledTasks.getScheduledTasks().stream()
                .map(ScheduledTask::getTask)
                .filter(task -> task.toString().contains(DefaultBackgroundJobs.class.getName()))
                .map(FixedDelayTask.class::cast)
                .toList();

        assertThat(planned).allMatch(task -> task.getInitialDelayDuration().equals(Duration.ofMinutes(1)));

        Map<Long, List<FixedDelayTask>> byMinutes = planned.stream()
                .collect(groupingBy(task -> task.getIntervalDuration().toMinutes(), mapping(task -> task, toList())));

        assertThat(byMinutes).containsOnlyKeys(1L, 5L, 10L, 60L);
        assertThat(byMinutes.get(1L)).hasSize(4);
        assertThat(byMinutes.get(5L)).hasSize(4);
        assertThat(byMinutes.get(10L)).hasSize(1);
        assertThat(byMinutes.get(60L)).hasSize(realJobs.findAll().size() - 9);
    }

    /** Otherwise only one of them would run. */
    @Test
    void refusesTwoJobsWithTheSameName() {
        assertThatThrownBy(() -> createWith(new TestJob(), new TestJob()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(JOB);
    }

    // How one job is doing

    @Test
    void isNewBeforeItsFirstRun() {
        assertThat(state()).isEqualTo(new BackgroundJobState(JOB, Status.NEW, null, null, 0, null));
        assertThat(jobs.exists(JOB)).isTrue();
        assertThat(jobs.exists("another-job")).isFalse();
    }

    @Test
    void remembersThatItWorked() {
        jobs.start(JOB);
        awaitStatus(Status.WORKED);

        assertThat(testJob.runs).hasValue(1);
        assertThat(state().lastRunAt()).isCloseTo(Instant.now(), within(10, ChronoUnit.SECONDS));
        assertThat(state().lastWorkedAt()).isEqualTo(state().lastRunAt());
        assertThat(state().hasProblem()).isFalse();
    }

    @Test
    void afterAnErrorItStillKnowsWhenItWorked(CapturedOutput output) {
        jobs.start(JOB);
        awaitStatus(Status.WORKED);
        Instant workedAt = state().lastWorkedAt();

        testJob.work = () -> {
            throw new IllegalStateException("Expected by the test");
        };
        jobs.start(JOB);
        awaitStatus(Status.FAILED);

        assertThat(state().lastWorkedAt()).isEqualTo(workedAt);
        assertThat(state().lastRunAt()).isAfter(workedAt);
        assertThat(state().hasProblem()).isTrue();
        assertThat(output).contains("Job " + JOB + " failed", "Expected by the test");

        // One error must not stop the job for ever.
        testJob.work = () -> {};
        jobs.start(JOB);
        awaitStatus(Status.WORKED);
    }

    @Test
    void saysThatItIsRunning() throws Exception {
        CountDownLatch end = new CountDownLatch(1);
        testJob.work = () -> waitFor(end);

        jobs.start(JOB);

        assertThat(state().status()).isEqualTo(Status.RUNNING);

        end.countDown();
        awaitStatus(Status.WORKED);
    }

    @Test
    void isLateAfterThreeHours() {
        jobs.start(JOB);
        awaitStatus(Status.WORKED);
        appRunsFor(Duration.ofHours(4));

        timePasses("2 hours 55 minutes");
        assertThat(state().status()).isEqualTo(Status.WORKED);

        timePasses("10 minutes");
        assertThat(state().status()).isEqualTo(Status.LATE);
        assertThat(state().hasProblem()).isTrue();
    }

    /** For example, it hangs. */
    @Test
    void isLateWhenItNeverEnds() {
        runs.start(JOB);
        appRunsFor(Duration.ofHours(4));
        timePasses("4 hours");

        assertThat(state().status()).isEqualTo(Status.LATE);
    }

    @Test
    void isLateWhenItNeverStarted() {
        appRunsFor(Duration.ofHours(4));

        assertThat(state().status()).isEqualTo(Status.LATE);
    }

    /** Otherwise every job would look broken for a minute after each start. */
    @Test
    void theTimeWhenTheAppWasOffDoesNotCount() {
        jobs.start(JOB);
        awaitStatus(Status.WORKED);
        timePasses("2 days");

        assertThat(state().status()).isEqualTo(Status.WORKED);
    }

    // Single things that failed

    @Test
    void startingTriesFailedThingsAgain() {
        UUID broken = UUID.randomUUID();
        AtomicInteger triesOfTheThing = new AtomicInteger();
        testJob.work = () -> dueWork.run(JOB, List.of(broken), _ -> {
            if (triesOfTheThing.incrementAndGet() == 1) {
                throw new IllegalStateException("Expected by the test");
            }
        });

        jobs.start(JOB);
        awaitStatus(Status.WORKED);

        assertThat(state().failedItems()).isOne();
        assertThat(state().nextTryAt())
                .isCloseTo(Instant.now().plus(5, ChronoUnit.MINUTES), within(10, ChronoUnit.SECONDS));

        // Without this, the thing would wait for five minutes.
        jobs.start(JOB);
        await().untilAsserted(() -> assertThat(triesOfTheThing).hasValue(2));
        await().untilAsserted(() -> assertThat(state().failedItems()).isZero());
        assertThat(state().nextTryAt()).isNull();
    }

    /** Two copies would do the same thing at the same time. */
    @Test
    void startingDoesNotTouchAThingThatSomebodyWorksOn() {
        UUID thing = UUID.randomUUID();
        assertThat(tries.take(JOB, thing)).contains(1);

        assertThat(state().failedItems()).isZero();
        tries.endWaits(JOB);

        assertThat(tries.take(JOB, thing)).isEmpty();
    }

    /** Such as a file that its owner took out of the trash after it failed. */
    @Test
    void forgetsAFailedThingThatIsNotDueAnymore() {
        UUID thing = UUID.randomUUID();
        tries.take(JOB, thing);
        tries.saveFailure(JOB, thing);
        assertThat(state().failedItems()).isOne();

        jdbc.sql("UPDATE job_tries SET next_try_at = now() - INTERVAL '3 hours' WHERE item_id = ?")
                .param(thing)
                .update();

        assertThat(state().failedItems()).isZero();
    }

    // Helpers

    private DefaultBackgroundJobs createWith(TestJob... testJobs) {
        StaticListableBeanFactory beans = new StaticListableBeanFactory();

        for (int i = 0; i < testJobs.length; i++) {
            beans.addBean("testJob" + i, testJobs[i]);
        }

        DefaultBackgroundJobs created = new DefaultBackgroundJobs(beans, scheduler, runs, tries);
        created.configureTasks(new ScheduledTaskRegistrar());

        return created;
    }

    private BackgroundJobState state() {
        return jobs.findAll().getFirst();
    }

    private void awaitStatus(Status status) {
        await().untilAsserted(() -> assertThat(state().status()).isEqualTo(status));
    }

    private void appRunsFor(Duration time) {
        ReflectionTestUtils.setField(jobs, "appStartedAt", Instant.now().minus(time));
    }

    private void timePasses(String time) {
        jdbc.sql("""
                        UPDATE job_runs
                        SET started_at = started_at - CAST(:time AS INTERVAL),
                            ended_at = ended_at - CAST(:time AS INTERVAL)
                        WHERE job = :job
                        """).param("time", time).param("job", JOB).update();
    }

    private static void waitFor(CountDownLatch end) {
        try {
            assertThat(end.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException exception) {
            throw new IllegalStateException(exception);
        }
    }

    static class TestJob {

        final AtomicInteger runs = new AtomicInteger();
        volatile Runnable work = () -> {};

        @BackgroundJob(JOB)
        void run() {
            runs.incrementAndGet();
            work.run();
        }
    }
}
