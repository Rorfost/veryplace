package com.veryplace.notification.internal;

import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.notification.Notification;
import com.veryplace.notification.Notification.Item;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The words of each message as an email. */
@Component
@RequiredArgsConstructor
class NotificationEmails {

    private final FrontendProperties frontend;

    EmailMessage write(String address, Notification notification) {
        return switch (notification.kind()) {
            case TASK_REMINDER -> taskReminder(address, notification.items());
        };
    }

    private EmailMessage taskReminder(String address, List<Item> tasks) {
        var paragraphs = new ArrayList<String>();
        tasks.forEach(task -> paragraphs.add(describe(task)));
        paragraphs.add("You get this email because you set a reminder on VeryPlace.");

        if (tasks.size() == 1) {
            Item task = tasks.getFirst();

            return new EmailMessage(
                    address,
                    "Reminder: " + task.title(),
                    paragraphs,
                    new EmailButton("Open the task", frontend.addressOf("/tasks/" + task.sourceId())));
        }

        return new EmailMessage(
                address,
                "Reminder: %d tasks".formatted(tasks.size()),
                paragraphs,
                new EmailButton("Open my tasks", frontend.addressOf("/tasks")));
    }

    private static String describe(Item item) {
        return item.details() == null ? item.title() : "%s – %s".formatted(item.title(), item.details());
    }
}
