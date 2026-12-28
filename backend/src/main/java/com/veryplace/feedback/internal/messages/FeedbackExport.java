package com.veryplace.feedback.internal.messages;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.feedback.FeedbackKind;
import com.veryplace.feedback.internal.persistence.FeedbackEntity;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.screenshots.ScreenshotService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

/** The messages that the user sent us. The website does not show them, so this is the only place to read them again. */
@Component
@RequiredArgsConstructor
class FeedbackExport implements ExportPart {

    private static final Limit AT_ONCE = Limit.of(100);

    private final FeedbackRepository feedback;
    private final ScreenshotService screenshots;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        List<ExportedMessage> written = ExportPages.read(
                        after -> feedback.findAfter(accountId, after, AT_ONCE), FeedbackEntity::getId)
                .map(message -> ExportedMessage.from(message, writeScreenshot(message, files)))
                .toList();

        files.addJsonList("feedback", written.stream());
    }

    private String writeScreenshot(FeedbackEntity message, ExportFiles files) {
        UUID screenshotId = message.getScreenshotId();

        return screenshotId == null
                ? null
                : files.addFile(ExportName.in("feedback", "screenshot", ".jpg"), () -> screenshots.open(screenshotId))
                        .orElse(null);
    }

    /**
     * @param page where the user was
     * @param screenshotPath where the picture is in the export. Missing when there is none
     */
    private record ExportedMessage(
            FeedbackKind kind,
            String message,
            String page,
            String browser,
            String system,
            Integer windowWidth,
            Integer windowHeight,
            String screenshotPath,
            Instant createdAt) {

        static ExportedMessage from(FeedbackEntity message, String screenshotPath) {
            return new ExportedMessage(
                    message.getKind(),
                    message.getMessage(),
                    message.getPage(),
                    message.getBrowser(),
                    message.getSystem(),
                    message.getWindowWidth(),
                    message.getWindowHeight(),
                    screenshotPath,
                    message.getCreatedAt());
        }
    }
}
