package com.veryplace.admin.internal.system;

import com.veryplace.common.BackgroundJobState;
import com.veryplace.common.FailedEvents.GivenUpEvents;
import com.veryplace.common.FailedEvents.WaitingEvents;
import java.util.List;

/**
 * @param waitingEvents emails that failed and get a new try, one entry for each kind
 * @param givenUpEvents emails that will never go out, from the last 30 days
 */
record JobsResponse(
        List<BackgroundJobState> jobs, List<WaitingEvents> waitingEvents, List<GivenUpEvents> givenUpEvents) {}
