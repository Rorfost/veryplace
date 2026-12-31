package com.veryplace.admin.internal.feedback;

import com.veryplace.common.ApiErrors;
import com.veryplace.feedback.FeedbackKind;
import com.veryplace.feedback.FeedbackMessageDetails;
import com.veryplace.feedback.FeedbackMessagePage;
import com.veryplace.feedback.FeedbackMessages;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.errors.FeedbackNotFoundException;
import com.veryplace.feedback.errors.ScreenshotNotFoundException;
import com.veryplace.feedback.errors.ScreenshotsOffException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/feedback")
@RequiredArgsConstructor
class AdminFeedbackController {

    private final FeedbackMessages messages;

    @Operation(summary = "List what users told us", description = "The newest message is first.")
    @GetMapping
    FeedbackMessagePage listFeedback(
            @RequestParam WorkStatus status,
            @Parameter(description = "Leave it out for all kinds.") @RequestParam(required = false) FeedbackKind kind,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {

        return messages.findPage(status, kind, cursor);
    }

    @Operation(summary = "Show one message", description = "Together with the user who sent it.")
    @ApiErrors(FeedbackNotFoundException.class)
    @GetMapping("/{feedbackId}")
    FeedbackMessageDetails showFeedback(@PathVariable UUID feedbackId) {
        return messages.find(feedbackId);
    }

    @Operation(
            summary = "Change how far the admin is with a message",
            description = "The person who wrote it does not get an email.")
    @ApiErrors(FeedbackNotFoundException.class)
    @PatchMapping("/{feedbackId}")
    FeedbackMessageDetails changeFeedback(
            @PathVariable UUID feedbackId, @Valid @RequestBody UpdateFeedbackRequest request) {

        return messages.changeStatus(feedbackId, request.status());
    }

    @Operation(summary = "Show the picture of a message", description = "A JPEG. It goes away after 90 days.")
    @ApiErrors({FeedbackNotFoundException.class, ScreenshotNotFoundException.class, ScreenshotsOffException.class})
    @GetMapping(path = "/{feedbackId}/screenshot", produces = MediaType.IMAGE_JPEG_VALUE)
    byte[] showScreenshot(@PathVariable UUID feedbackId) throws IOException {
        // The whole picture first, so a problem with the storage still gives a real error.
        try (InputStream screenshot = messages.openScreenshot(feedbackId)) {
            return screenshot.readAllBytes();
        }
    }
}
