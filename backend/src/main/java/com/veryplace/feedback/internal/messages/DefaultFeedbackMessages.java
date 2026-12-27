package com.veryplace.feedback.internal.messages;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.feedback.FeedbackKind;
import com.veryplace.feedback.FeedbackMessage;
import com.veryplace.feedback.FeedbackMessageDetails;
import com.veryplace.feedback.FeedbackMessagePage;
import com.veryplace.feedback.FeedbackMessages;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.errors.FeedbackNotFoundException;
import com.veryplace.feedback.internal.persistence.FeedbackEntity;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.screenshots.ScreenshotService;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultFeedbackMessages implements FeedbackMessages {

    private static final int PAGE_SIZE = 20;

    private final FeedbackRepository feedback;
    private final ScreenshotService screenshots;
    private final AccountService accounts;

    @Override
    @Transactional(readOnly = true)
    public FeedbackMessagePage findPage(WorkStatus status, FeedbackKind kind, UUID cursor) {
        Set<FeedbackKind> kinds = kind == null ? EnumSet.allOf(FeedbackKind.class) : Set.of(kind);
        // One more than we show, so we know if there is another page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<FeedbackEntity> found = cursor == null
                ? feedback.findNewest(status, kinds, limit)
                : feedback.findOlderThan(status, kinds, cursor, limit);

        List<FeedbackMessage> page = found.stream()
                .limit(PAGE_SIZE)
                .map(DefaultFeedbackMessages::describe)
                .toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new FeedbackMessagePage(page, nextCursor);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackMessageDetails find(UUID feedbackId) {
        return describeWithSender(load(feedbackId));
    }

    @Override
    @Transactional
    public FeedbackMessageDetails changeStatus(UUID feedbackId, WorkStatus status) {
        FeedbackEntity message = load(feedbackId);

        message.changeStatus(status);

        return describeWithSender(message);
    }

    /** Not in a transaction, because the storage service can be slow. */
    @Override
    public InputStream openScreenshot(UUID feedbackId) {
        return screenshots.open(load(feedbackId).getScreenshotId());
    }

    private FeedbackEntity load(UUID feedbackId) {
        return feedback.findById(feedbackId).orElseThrow(FeedbackNotFoundException::new);
    }

    private FeedbackMessageDetails describeWithSender(FeedbackEntity message) {
        FeedbackMessageDetails.Sender sender =
                accounts.findById(message.getAccountId()).map(this::describe).orElse(null);

        return new FeedbackMessageDetails(describe(message), sender);
    }

    private FeedbackMessageDetails.Sender describe(Account account) {
        return new FeedbackMessageDetails.Sender(
                accounts.findUsername(account.id()).orElse(null), account.email());
    }

    private static FeedbackMessage describe(FeedbackEntity message) {
        return new FeedbackMessage(
                message.getId(),
                message.getStatus(),
                message.getKind(),
                message.getMessage(),
                message.getPage(),
                message.getBrowser(),
                message.getSystem(),
                message.getWindowWidth(),
                message.getWindowHeight(),
                message.getScreenshotId() != null,
                message.getCreatedAt());
    }
}
