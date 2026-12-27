package com.veryplace.common.internal.jobs;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.FailedEvents;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.AbandonPolicy.Decision;
import org.springframework.modulith.events.EventPublication;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.stereotype.Service;

/**
 * Handles events again that failed, such as an email that could not go out.
 *
 * <p>Spring Modulith does the work. Alone, it would try without a break, and two copies of the backend could send the
 * same email at the same moment. {@link JobTries} stops both.
 */
@Slf4j
@Service
@RequiredArgsConstructor
class DefaultFailedEvents implements FailedEvents {

    static final String JOB = "handle-failed-events";

    /** Nobody waits longer than this for an email, such as the link for a new password. */
    private static final Duration USEFUL_FOR = Duration.ofDays(1);

    /**
     * The first try may have created the link for the email. A new one is possible only a minute later. Without this
     * wait, the next try would do nothing, and the email would be lost.
     */
    static final Duration FIRST_WAIT = Duration.ofMinutes(2);

    /** Events that still wait are in it too, so they must not fill it. */
    private static final int AT_ONCE = 1000;

    private final FailedEventPublications failedEvents;
    private final FailedEventCounts counts;
    private final JobTries tries;

    @BackgroundJob(value = JOB, everyMinutes = 5)
    void tryAgain() {
        counts.deleteOldGivenUp();
        failedEvents.applyAbandonPolicy(this::decide);

        failedEvents.resubmit(ResubmissionOptions.defaults()
                .withBatchSize(AT_ONCE)
                .withMinAge(FIRST_WAIT)
                .withFilter(event -> tries.take(JOB, event.getIdentifier()).isPresent()));
    }

    @Override
    public List<WaitingEvents> findWaiting() {
        return counts.findWaiting();
    }

    @Override
    public List<GivenUpEvents> findGivenUp() {
        return counts.findGivenUp();
    }

    @Override
    public void tryAllAgain() {
        counts.endWaits();
        tryAgain();
    }

    /** Spring Modulith deletes an event that we give up. */
    private Decision decide(EventPublication event) {
        if (event.getPublicationDate().isAfter(Instant.now().minus(USEFUL_FOR))) {
            return Decision.RETAIN;
        }

        // Only its kind, because an event can hold an email address.
        String kind = event.getEvent().getClass().getSimpleName();

        log.error("Gave up an event after one day, type={}", kind);
        counts.saveGivenUp(event.getIdentifier(), kind);

        return Decision.ABANDON;
    }
}
