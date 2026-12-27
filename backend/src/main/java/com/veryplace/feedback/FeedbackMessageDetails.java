package com.veryplace.feedback;

import io.swagger.v3.oas.annotations.media.Schema;

/** @param sender empty when the user deleted the account */
public record FeedbackMessageDetails(
        FeedbackMessage message, @Schema(nullable = true) Sender sender) {

    /**
     * For an answer from the admin.
     *
     * @param username empty when the user did not choose one yet
     */
    public record Sender(@Schema(nullable = true) String username, String email) {

        /** Leaves everything out, because this could appear in the logs. */
        @Override
        public String toString() {
            return "Sender[hidden]";
        }
    }
}
