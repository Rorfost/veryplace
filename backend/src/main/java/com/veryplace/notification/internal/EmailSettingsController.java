package com.veryplace.notification.internal;

import com.veryplace.notification.NotificationTopic;
import com.veryplace.notification.internal.persistence.TopicRepository;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Which emails about collections somebody wants. */
@RestController
@RequestMapping("/api/v1/email-settings")
@RequiredArgsConstructor
class EmailSettingsController {

    private final TopicRepository topics;

    @Operation(
            summary = "Show which emails I get",
            description = "Emails about my account and the reminders that I chose always come.")
    @GetMapping
    EmailSettingsResponse showEmailSettings(@AuthenticationPrincipal UUID accountId) {
        return EmailSettingsResponse.from(topics.findOff(accountId));
    }

    @Operation(
            summary = "Turn some emails on or off",
            description = "Send all four switches. Emails about the login and the safety of the account always come.")
    @PutMapping
    @Transactional
    public EmailSettingsResponse changeEmailSettings(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody EmailSettingsRequest request) {
        topics.change(accountId, NotificationTopic.WORK, request.work());
        topics.change(accountId, NotificationTopic.VOTES, request.votes());
        topics.change(accountId, NotificationTopic.WAITING_THINGS, request.waitingThings());
        topics.change(accountId, NotificationTopic.FOLLOWS, request.follows());

        return EmailSettingsResponse.from(topics.findOff(accountId));
    }

    record EmailSettingsRequest(
            @NotNull Boolean work,
            @NotNull Boolean votes,
            @NotNull Boolean waitingThings,
            @NotNull Boolean follows) {}

    /**
     * @param work somebody gave me something, or finished something in my collection
     * @param votes a vote of mine ended, or my vote is missing
     * @param waitingThings somebody sent something for my collection
     * @param follows something is new in a collection that I follow
     */
    record EmailSettingsResponse(boolean work, boolean votes, boolean waitingThings, boolean follows) {

        static EmailSettingsResponse from(Set<NotificationTopic> off) {
            return new EmailSettingsResponse(
                    !off.contains(NotificationTopic.WORK),
                    !off.contains(NotificationTopic.VOTES),
                    !off.contains(NotificationTopic.WAITING_THINGS),
                    !off.contains(NotificationTopic.FOLLOWS));
        }
    }
}
