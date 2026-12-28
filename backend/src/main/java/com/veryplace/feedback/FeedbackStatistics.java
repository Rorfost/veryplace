package com.veryplace.feedback;

import java.time.Instant;

/** The numbers of everything that people sent us, for the module {@code admin}. */
public interface FeedbackStatistics {

    FeedbackNumbers count();

    HandledReports countHandled(Instant since);
}
