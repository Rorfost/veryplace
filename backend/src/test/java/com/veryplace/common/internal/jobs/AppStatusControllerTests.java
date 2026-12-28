package com.veryplace.common.internal.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.veryplace.common.BackgroundJobState;
import com.veryplace.common.BackgroundJobState.Status;
import com.veryplace.common.BackgroundJobs;
import com.veryplace.common.FailedEvents;
import com.veryplace.common.FailedEvents.GivenUpEvents;
import com.veryplace.common.FailedEvents.WaitingEvents;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppStatusControllerTests {

    @Mock
    BackgroundJobs jobs;

    @Mock
    FailedEvents events;

    @Mock
    JobTries tries;

    AppStatusController controller;

    @BeforeEach
    void everythingWorks() {
        controller = new AppStatusController(jobs, events, tries);
        lastRunWas(Status.WORKED);
    }

    @ParameterizedTest
    @EnumSource(Status.class)
    void aJobThatFailsOrDoesNotRunIsAProblem(Status status) {
        lastRunWas(status);

        assertThat(statusCode()).isEqualTo(status == Status.FAILED || status == Status.LATE ? 503 : 200);
    }

    @Test
    void oneThingThatFailsAgainAndAgainIsAProblem() {
        when(tries.somethingFailsAgainAndAgain()).thenReturn(true);

        assertThat(statusCode()).isEqualTo(503);
    }

    @Test
    void anEmailIsAProblemOnlyAfterALongWait() {
        when(events.findWaiting()).thenReturn(List.of(waitingSince(Duration.ofMinutes(30))));
        assertThat(statusCode()).isEqualTo(200);

        when(events.findWaiting()).thenReturn(List.of(waitingSince(Duration.ofMinutes(90))));
        assertThat(statusCode()).isEqualTo(503);
    }

    @Test
    void anEmailThatWeGaveUpIsAProblemForOneDay() {
        when(events.findGivenUp()).thenReturn(List.of(givenUp(Duration.ofHours(23))));
        assertThat(statusCode()).isEqualTo(503);

        when(events.findGivenUp()).thenReturn(List.of(givenUp(Duration.ofHours(25))));
        assertThat(statusCode()).isEqualTo(200);
    }

    private int statusCode() {
        return controller.findStatus().getStatusCode().value();
    }

    private void lastRunWas(Status status) {
        when(jobs.findAll()).thenReturn(List.of(new BackgroundJobState("test-job", status, null, null, 0, null)));
    }

    private static WaitingEvents waitingSince(Duration time) {
        return new WaitingEvents("SignedUp", 1, Instant.now().minus(time), 2, Instant.now());
    }

    private static GivenUpEvents givenUp(Duration ago) {
        return new GivenUpEvents("SignedUp", 1, Instant.now().minus(ago));
    }
}
