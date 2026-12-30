package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.common.WebsiteAddress;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

/**
 * A note or a website. With an address, it is a website.
 *
 * @param text only for a note
 * @param url may start without "https://"
 * @param senderName who I am. Only needed without an account
 */
record SendThingRequest(
        @Size(max = 200, message = "must have at most 200 characters")
        String title,

        @Size(max = 10_000, message = "must have at most 10,000 characters")
        String text,

        @Size(max = WebsiteAddress.MAX_LENGTH, message = "must have at most 2,048 characters")
        String url,

        @Size(max = SENDER_LENGTH, message = SENDER_MESSAGE) String senderName) {

    static final int SENDER_LENGTH = 60;
    static final String SENDER_MESSAGE = "must have at most 60 characters";

    SendThingRequest {
        title = UserInput.onOneLine(title);
        text = UserInput.onManyLines(text);
        url = UserInput.onOneLine(url);
        senderName = UserInput.onOneLine(senderName);
    }

    @AssertTrue(message = "must have a text or an address")
    @Schema(hidden = true)
    boolean isSomething() {
        return title != null || text != null || url != null;
    }

    /** Leaves out all words, because this could appear in the logs. */
    @Override
    public String toString() {
        return "SendThingRequest[hidden]";
    }
}
