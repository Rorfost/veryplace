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
            case SURPRISE_SOON ->
                simple(
                        address,
                        "Your surprise opens in two days",
                        notification.items(),
                        "Look if something still waits for you. What you do not keep is not part of the surprise.",
                        "Open the collection");
            case WORK_GIVEN ->
                simple(
                        address,
                        "Somebody gave you something to do",
                        notification.items(),
                        "You see there what it is. If you cannot do it, give it back with one click.",
                        "Open my list");
            case WORK_REMINDER ->
                simple(
                        address,
                        "Your reminder",
                        notification.items(),
                        "You get this email because you set a reminder on VeryPlace.",
                        "Open my list");
            case WORK_DONE ->
                simple(
                        address,
                        "Somebody finished something",
                        notification.items(),
                        "You get this email at most once a day, because you switched it on in the collection.",
                        "Open the collection");
            case VOTE_ENDED ->
                simple(
                        address,
                        "A vote has ended",
                        notification.items(),
                        "Look at the result, and choose what you do.",
                        "See the result");
            case VOTE_REMINDER ->
                simple(
                        address,
                        "Your vote is missing",
                        List.of(),
                        "Somebody asks you to vote in a collection. You get this email only once for each vote.",
                        "Vote now",
                        notification.items().getFirst().path());
            case COLLECTION_NEWS ->
                simple(
                                address,
                                "Something is new in a collection",
                                notification.items(),
                                "You get this email because you follow the collection. We send it at most once a day.",
                                "Look at it")
                        .withStop(new EmailButton("Stop following", frontend.addressOf(notification.stopPath())));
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

    private EmailMessage simple(String address, String subject, List<Item> items, String end, String button) {
        // With several collections, the list of all of them is the right page.
        long pages = items.stream().map(Item::path).distinct().count();

        return simple(
                address,
                subject,
                items,
                end,
                button,
                pages == 1 ? items.getFirst().path() : "/collections");
    }

    /** Every email of this kind ends with the same way to turn it off. */
    private EmailMessage simple(
            String address, String subject, List<Item> items, String end, String button, String path) {
        var paragraphs = new ArrayList<String>();
        items.forEach(item -> paragraphs.add(describe(item)));
        paragraphs.add(end);
        paragraphs.add("You can choose your emails in the settings of VeryPlace.");

        return new EmailMessage(address, subject, paragraphs, new EmailButton(button, frontend.addressOf(path)));
    }

    private static String describe(Item item) {
        return item.details() == null ? item.title() : "%s – %s".formatted(item.title(), item.details());
    }
}
