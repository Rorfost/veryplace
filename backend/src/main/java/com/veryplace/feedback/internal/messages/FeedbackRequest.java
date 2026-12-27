package com.veryplace.feedback.internal.messages;

import com.veryplace.common.UserInput;
import com.veryplace.feedback.internal.persistence.FeedbackKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The user cannot correct the page or the size of the window. So a wrong one is left out, and never stops the message.
 *
 * @param page where the user was, such as "/links"
 * @param windowWidth in pixels, like the height
 */
record FeedbackRequest(
        @NotNull FeedbackKind kind,

        @NotBlank @Size(max = MAX_MESSAGE, message = "can have up to 5,000 characters")
        String message,

        @Schema(description = "We save only the path, never what comes after ? or #.", example = "/links")
        String page,

        Integer windowWidth,
        Integer windowHeight) {

    private static final int MAX_MESSAGE = 5_000;
    private static final int MAX_PAGE = 500;
    private static final int MAX_PIXELS = 20_000;

    FeedbackRequest {
        message = UserInput.removeSpacesAround(UserInput.removeBrokenCharacters(message));
        page = onlyThePath(UserInput.onOneLine(page));
        windowWidth = onlyPossible(windowWidth);
        windowHeight = onlyPossible(windowHeight);
    }

    /** The rest of an address can hold a secret, such as the key of a link or a token from an email. */
    private static String onlyThePath(String page) {
        if (page == null) {
            return null;
        }

        String path = page.split("[?#]", 2)[0];

        return path.startsWith("/") && path.length() <= MAX_PAGE ? path : null;
    }

    private static Integer onlyPossible(Integer pixels) {
        return pixels != null && pixels > 0 && pixels <= MAX_PIXELS ? pixels : null;
    }

    /** Leaves out what the user wrote, because this could appear in the logs. */
    @Override
    public String toString() {
        return "FeedbackRequest[hidden]";
    }
}
