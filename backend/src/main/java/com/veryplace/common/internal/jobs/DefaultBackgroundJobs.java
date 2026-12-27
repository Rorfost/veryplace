package com.veryplace.common.internal.jobs;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.BackgroundJobState;
import com.veryplace.common.BackgroundJobState.Status;
import com.veryplace.common.BackgroundJobs;
import com.veryplace.common.internal.jobs.JobRuns.JobRun;
import com.veryplace.common.internal.jobs.JobTries.FailedItems;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.core.MethodIntrospector;
import org.springframework.core.MethodIntrospector.MetadataLookup;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.ScheduledMethodRunnable;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;

/**
 * Finds every {@link BackgroundJob}, runs it again and again, and remembers how it went.
 *
 * <p>Spring could do the first two alone, with {@code @Scheduled}. But then only the logs would know about a job that
 * fails every time.
 */
@Slf4j
@Service
@RequiredArgsConstructor
class DefaultBackgroundJobs implements BackgroundJobs, SchedulingConfigurer {

    private static final Duration FIRST_WAIT = Duration.ofMinutes(1);

    /** Every job runs at least once in an hour. */
    private static final Duration LATE_AFTER = Duration.ofHours(3);

    private final ListableBeanFactory beans;
    private final TaskScheduler scheduler;
    private final JobRuns runs;
    private final JobTries tries;

    private final Map<String, Runnable> jobs = new TreeMap<>();

    private Instant appStartedAt;

    /** Spring calls it once, when the whole app is ready. */
    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        MetadataLookup<BackgroundJob> findJob = method -> AnnotationUtils.findAnnotation(method, BackgroundJob.class);

        appStartedAt = Instant.now();

        for (String beanName : beans.getBeanDefinitionNames()) {
            Class<?> type = beans.getType(beanName);

            if (type != null) {
                MethodIntrospector.selectMethods(ClassUtils.getUserClass(type), findJob)
                        .forEach((method, job) -> add(registrar, job, beans.getBean(beanName), method));
            }
        }
    }

    @Override
    public List<BackgroundJobState> findAll() {
        Map<String, JobRun> lastRuns = runs.findAll().stream().collect(toMap(JobRun::job, identity()));
        Map<String, FailedItems> failed = tries.countFailed().stream().collect(toMap(FailedItems::job, identity()));

        return jobs.keySet().stream()
                .map(name -> describe(name, lastRuns.get(name), failed.get(name)))
                .toList();
    }

    @Override
    public boolean exists(String name) {
        return jobs.containsKey(name);
    }

    @Override
    public void start(String name) {
        tries.endWaits(name);
        // Here and not in the other thread. So whoever asks now sees that the job is running.
        runs.start(name);
        scheduler.schedule(() -> run(name), Instant.now());
    }

    private void add(ScheduledTaskRegistrar registrar, BackgroundJob job, Object bean, Method method) {
        String name = job.value();
        var work = new ScheduledMethodRunnable(bean, AopUtils.selectInvocableMethod(method, bean.getClass()));

        if (jobs.putIfAbsent(name, work) != null) {
            throw new IllegalStateException("Two background jobs have the name " + name);
        }

        registrar.addFixedDelayTask(
                new FixedDelayTask(() -> startAndRun(name), Duration.ofMinutes(job.everyMinutes()), FIRST_WAIT));
    }

    private void startAndRun(String name) {
        runs.start(name);
        run(name);
    }

    private void run(String name) {
        boolean failed = true;

        try {
            jobs.get(name).run();
            failed = false;
        } catch (RuntimeException exception) {
            log.error("Job {} failed", name, exception);
        } finally {
            runs.end(name, failed);
        }
    }

    private BackgroundJobState describe(String name, JobRun lastRun, FailedItems failed) {
        return new BackgroundJobState(
                name,
                statusOf(lastRun),
                lastRun == null ? null : lastRun.endedAt(),
                lastRun == null ? null : lastRun.workedAt(),
                failed == null ? 0 : failed.items(),
                failed == null ? null : failed.nextTryAt());
    }

    private Status statusOf(JobRun lastRun) {
        // Also when it is still running, because then it hangs.
        if (isLate(lastRun)) {
            return Status.LATE;
        }

        if (lastRun == null) {
            return Status.NEW;
        }

        if (lastRun.isRunning()) {
            return Status.RUNNING;
        }

        return lastRun.failed() ? Status.FAILED : Status.WORKED;
    }

    /** The time when the app was off does not count. */
    private boolean isLate(JobRun lastRun) {
        Instant limit = Instant.now().minus(LATE_AFTER);

        return appStartedAt.isBefore(limit)
                && (lastRun == null || lastRun.startedAt().isBefore(limit));
    }
}
