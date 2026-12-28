package com.veryplace.common;

import java.time.Instant;
import java.util.List;

/**
 * Events that failed, such as an email that could not go out. For the module {@code admin}.
 *
 * <p>An event can hold an email address, so this never says more than its kind.
 */
public interface FailedEvents {

    /** What still gets a new try. The kind with the oldest event is first. */
    List<WaitingEvents> findWaiting();

    /** What will never be tried again, from the last 30 days. The newest is first. */
    List<GivenUpEvents> findGivenUp();

    /** Does not wait for the next planned try. Only what failed a moment ago still has to wait. */
    void tryAllAgain();

    /**
     * All events of one kind.
     *
     * @param kind the name of the event, such as "PasswordResetRequested"
     * @param firstFailedAt the oldest of them
     * @param tries of the one with the most tries
     * @param nextTryAt when the first of them gets its next try
     */
    record WaitingEvents(String kind, long events, Instant firstFailedAt, int tries, Instant nextTryAt) {}

    /** @param lastGivenUpAt the newest of them */
    record GivenUpEvents(String kind, long events, Instant lastGivenUpAt) {}
}
