package com.veryplace.comments.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** @param text plain text, also on several lines */
record NewCommentRequest(
        @NotEmpty(message = "must not be empty") @Size(max = 1000, message = "must have at most 1000 characters")
        String text) {

    NewCommentRequest {
        text = UserInput.onManyLines(text);
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NewCommentRequest[hidden]";
    }
}
