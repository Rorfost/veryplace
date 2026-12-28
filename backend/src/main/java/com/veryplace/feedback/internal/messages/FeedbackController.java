package com.veryplace.feedback.internal.messages;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.Browser;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/feedback")
@RequiredArgsConstructor
class FeedbackController {

    private final FeedbackService feedback;

    @Operation(
            summary = "Tell us about a problem or an idea",
            description =
                    "We save the message with the account, the page, the size of the window, and the names of the browser and"
                            + " its system. Everything goes away after one year.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FeedbackResponse sendFeedback(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody FeedbackRequest request,
            HttpServletRequest http) {

        return new FeedbackResponse(feedback.send(accountId, request, Browser.of(http)));
    }
}
