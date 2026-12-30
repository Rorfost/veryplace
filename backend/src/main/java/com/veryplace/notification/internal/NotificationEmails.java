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
            case WAITING_THINGS -> waitingThings(address, notification.items());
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

    private EmailMessage waitingThings(String address, List<Item> collections) {
        var paragraphs = new ArrayList<String>();
        collections.forEach(collection -> paragraphs.add(describe(collection)));
        paragraphs.add(
                "Only you can see them. Keep what you like, and delete the rest. After 30 days, they are deleted.");
        paragraphs.add("You get this email because people can add things to a collection of yours. We send it at most"
                + " once a day.");

        String page = collections.size() == 1
                ? "/collections/%s/waiting".formatted(collections.getFirst().sourceId())
                : "/collections";

        return new EmailMessage(
                address,
                "New things wait for you",
                paragraphs,
                new EmailButton("Look at them", frontend.addressOf(page)));
    }

    private static String describe(Item item) {
        return item.details() == null ? item.title() : "%s – %s".formatted(item.title(), item.details());
    }
}
