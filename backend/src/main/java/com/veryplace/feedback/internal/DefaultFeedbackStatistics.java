package com.veryplace.feedback.internal;

import com.veryplace.feedback.FeedbackNumbers;
import com.veryplace.feedback.FeedbackStatistics;
import com.veryplace.feedback.HandledReports;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportDecisionRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultFeedbackStatistics implements FeedbackStatistics {

    private final ReportCaseRepository cases;
    private final FeedbackRepository feedback;
    private final ReportDecisionRepository decisions;

    @Override
    @Transactional(readOnly = true)
    public FeedbackNumbers count() {
        return new FeedbackNumbers(
                cases.countByStatus(WorkStatus.NEW),
                cases.countByStatus(WorkStatus.IN_PROGRESS),
                feedback.countByStatus(WorkStatus.NEW),
                feedback.countByStatus(WorkStatus.IN_PROGRESS));
    }

    @Override
    @Transactional(readOnly = true)
    public HandledReports countHandled(Instant since) {
        return decisions.countHandled(since);
    }
}
