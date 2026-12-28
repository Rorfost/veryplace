package com.veryplace.feedback.internal.messages;

import com.veryplace.common.BackgroundJob;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Deletes old feedback. By then, we have solved the problem, or it is not important anymore. */
@Component
@RequiredArgsConstructor
public class FeedbackCleanup {

    private static final Duration KEEP_MESSAGES = Duration.ofDays(365);

    private final FeedbackRepository feedback;

    @BackgroundJob("delete-old-feedback")
    @Transactional
    public void deleteOldMessages() {
        feedback.deleteOlderThan(Instant.now().minus(KEEP_MESSAGES));
    }
}
