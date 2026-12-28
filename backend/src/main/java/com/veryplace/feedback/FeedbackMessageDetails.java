package com.veryplace.feedback;

import com.veryplace.account.User;
import io.swagger.v3.oas.annotations.media.Schema;

/** @param sender who gets the answer of the admin. Empty when this account does not exist anymore */
public record FeedbackMessageDetails(
        FeedbackMessage message, @Schema(nullable = true) User sender) {}
