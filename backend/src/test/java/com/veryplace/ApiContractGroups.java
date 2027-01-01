package com.veryplace;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Sorts the addresses of the API into chapters, so a reader finds them. The first chapter that fits an address gets it. */
final class ApiContractGroups {

    private static final String PREFIX = "/api/v1/";

    private static final Map<String, List<Chapter>> PARTS = new LinkedHashMap<>();

    static {
        PARTS.put(
                "Start",
                List.of(
                        new Chapter(
                                "Login and sign-up",
                                "Makes an account, logs in and out, and helps with a lost password.",
                                "auth/|csrf-token"),
                        new Chapter(
                                "Health",
                                "Says if VeryPlace works. Made for programs that watch the app.",
                                "status|health")));

        PARTS.put(
                "Account",
                List.of(
                        new Chapter(
                                "Security",
                                "The devices with a login, the password, the email, and what happened before.",
                                "sessions|accounts/me/(password|email-change|security-events)"),
                        new Chapter(
                                "Settings",
                                "The theme, the time zone, and which emails somebody gets.",
                                "accounts/me/settings|email-settings"),
                        new Chapter(
                                "Export and deletion",
                                "Downloads all data, or deletes the account.",
                                "accounts/me/(export|deletion)"),
                        new Chapter(
                                "Without an account",
                                "People can share a link or a text before they have an account, and keep it later.",
                                "guest-|accounts/me/guest-items"),
                        new Chapter(
                                "Profile",
                                "The name, the username and the photo of the user who is logged in.",
                                "accounts/me|username-availability|profile-photos"),
                        new Chapter("Feedback", "Tells us about a problem or an idea.", "feedback")));

        PARTS.put(
                "Things",
                List.of(
                        new Chapter(
                                "Home, search and trash",
                                "What somebody needs today, one search for everything, and what was deleted.",
                                "dashboard|search|trash"),
                        new Chapter(
                                "Votes",
                                "People in a collection ask a question and decide together.",
                                "votes|collections/[^/]+/votes"),
                        new Chapter(
                                "Comments",
                                "The owner of a collection and the invited people talk about it.",
                                "collection-comments|collections/[^/]+/comments"),
                        new Chapter(
                                "Work",
                                "Who does what in a collection.",
                                "my-work|collections/[^/]+/(work|given-work|things/[^/]+/(take|work-place))"),
                        new Chapter(
                                "Collecting",
                                "Other people send things into a collection with a link. The owner decides what stays.",
                                "collecting|waiting-files|collections/[^/]+/(collecting|waiting-things)"),
                        new Chapter(
                                "Collections",
                                "One place for everything about one topic, with sections, an order, steps and a cover.",
                                "collections|collection-places|ready-starts|joined-things|saved-copies|stopped-follows"),
                        new Chapter("Notes", "Texts with a format, pictures and old versions.", "notes"),
                        new Chapter("Tasks", "Things to do, with a date and a priority.", "tasks"),
                        new Chapter("Bookmarks", "Websites to keep, also from another browser.", "bookmarks"),
                        new Chapter(
                                "Files", "Uploads and downloads, and how much space is free.", "files|file-storage"),
                        new Chapter("Tags", "Words that belong to notes, tasks and bookmarks.", "tags")));

        PARTS.put(
                "Sharing",
                List.of(
                        new Chapter("Short links", "Makes a long address short, and counts its opens.", "links"),
                        new Chapter("Texts", "Shares a text or code with one link.", "texts"),
                        new Chapter(
                                "Secrets",
                                "A text that opens one time. The browser locks it, so we cannot read it.",
                                "secrets"),
                        new Chapter(
                                "People and links",
                                "Who can open a thing, with which right, and all links to it.",
                                "access|thing-links|shared-with-me|shared-by-me|blocked-people"),
                        new Chapter("Public profile", "The own page that everybody can see.", "my-profile")));

        PARTS.put(
                "Community",
                List.of(
                        new Chapter(
                                "Discover",
                                "Collections that everybody can find, and the thanks for them.",
                                "public-collections|followed-collections|shared-collection/community"),
                        new Chapter(
                                "Followers",
                                "People follow the authors of public collections.",
                                "my-followers|followed-people|profiles/[^/]+/(follow|community)")));

        PARTS.put(
                "Visitors",
                List.of(
                        new Chapter(
                                "Shared things",
                                "What a visitor sees behind a link. Most of these need no login.",
                                "shared-"),
                        new Chapter("Public pages", "Profiles that are public.", "profiles"),
                        new Chapter("Reports", "Tells us about spam or something harmful.", "content-reports"),
                        new Chapter(
                                "Website",
                                "A message to everybody, and the counter of visits.",
                                "announcement|visits")));

        PARTS.put(
                "Admin",
                List.of(
                        new Chapter(
                                "Admin access",
                                "Opens and locks the admin area. It needs the password and a code from a phone.",
                                "admin/(access|actions)"),
                        new Chapter(
                                "Admin numbers",
                                "How many people use VeryPlace. Never what somebody saved.",
                                "admin/(overview|daily-numbers)"),
                        new Chapter(
                                "Admin users",
                                "The accounts, and what an admin can do with them.",
                                "admin/(users|top-users|banned-usernames)"),
                        new Chapter(
                                "Admin reports",
                                "What people reported, and their messages to us.",
                                "admin/(report-cases|feedback)"),
                        new Chapter(
                                "Admin system",
                                "Switches for parts of the app, background jobs and the database.",
                                "admin/(controls|jobs|failed-events|database)")));
    }

    private ApiContractGroups() {}

    static void addTo(OpenAPI contract) {
        contract.tags(chapters()
                .map(chapter -> new Tag().name(chapter.name()).description(chapter.text()))
                .toList());

        // Not a part of the standard, but the usual programs that show a contract know it.
        contract.addExtension(
                "x-tagGroups",
                PARTS.entrySet().stream()
                        .map(part -> new Part(
                                part.getKey(),
                                part.getValue().stream().map(Chapter::name).toList()))
                        .toList());
    }

    static String chapterOf(String address) {
        return chapters()
                .filter(chapter -> chapter.has(address))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Add a chapter for " + address + " in ApiContractGroups"))
                .name();
    }

    private static Stream<Chapter> chapters() {
        return PARTS.values().stream().flatMap(List::stream);
    }

    private record Part(String name, List<String> tags) {}

    /** @param addresses a pattern for how the address goes on after "/api/v1/" */
    private record Chapter(String name, String text, Pattern addresses) {

        Chapter(String name, String text, String addresses) {
            this(name, text, Pattern.compile(addresses));
        }

        boolean has(String address) {
            return addresses.matcher(address.substring(PREFIX.length())).lookingAt();
        }
    }
}
