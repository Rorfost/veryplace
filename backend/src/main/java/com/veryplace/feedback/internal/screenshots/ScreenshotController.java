package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.feedback.errors.FeedbackNotFoundException;
import com.veryplace.feedback.errors.ScreenshotsOffException;
import io.swagger.v3.oas.annotations.Operation;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/feedback/{feedbackId}/screenshot")
@RequiredArgsConstructor
class ScreenshotController {

    private final ScreenshotService screenshots;

    @Operation(
            summary = "Add a picture to a message",
            description = "Send a form with one field \"file\": a JPEG or a PNG with at most 4,194,304 pixels (such as"
                    + " 2048 x 2048), and at most 8192 pixels on one side. We draw it again and do not keep the"
                    + " file. It works for one hour after the message, and takes the place of the picture before."
                    + " Nobody but the admin can open it, and it goes away after 90 days.")
    @ApiErrors({
        FeedbackNotFoundException.class,
        InvalidScreenshotException.class,
        FileTooLargeException.class,
        ScreenshotsOffException.class,
        TooManyRequestsException.class
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    void addScreenshot(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID feedbackId, @RequestPart MultipartFile file)
            throws IOException {

        screenshots.add(accountId, feedbackId, file.getInputStream());
    }
}
