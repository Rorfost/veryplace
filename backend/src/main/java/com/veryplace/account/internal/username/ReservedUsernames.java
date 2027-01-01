package com.veryplace.account.internal.username;

import java.util.Set;

/**
 * Usernames that only {@link OurAccounts} can take. With another account, people could believe that VeryPlace itself is
 * writing.
 */
public final class ReservedUsernames {

    private static final String OUR_NAME = "veryplace";

    /** The website shows links such as /s/raj/photo-course as an example. They must not belong to a stranger. */
    private static final String NAME_IN_EXAMPLES = "raj";

    /** Without "_", because "ad_min" looks like "admin". */
    private static final Set<String> NAMES = Set.of(
            // People who work for a website
            "admin",
            "administrator",
            "admins",
            "founder",
            "mod",
            "moderator",
            "moderators",
            "mods",
            "official",
            "verified",
            "owner",
            "root",
            "staff",
            "superadmin",
            "superuser",
            "sysadmin",
            "system",
            "team",

            // Addresses that people write to
            "abuse",
            "billing",
            "contact",
            "feedback",
            "help",
            "helpdesk",
            "hostmaster",
            "info",
            "legal",
            "mail",
            "noreply",
            "payment",
            "payments",
            "postmaster",
            "press",
            "privacy",
            "sales",
            "security",
            "service",
            "support",
            "webmaster",

            // Pages and parts of the app
            "about",
            "account",
            "accounts",
            "api",
            "app",
            "auth",
            "blog",
            "bookmarks",
            "calendar",
            "collections",
            "dashboard",
            "docs",
            "email",
            "faq",
            "files",
            "home",
            "links",
            "login",
            "logout",
            "news",
            "notes",
            "notifications",
            "password",
            "pricing",
            "profile",
            "profiles",
            "register",
            "report",
            "reports",
            "search",
            "secrets",
            "settings",
            "share",
            "shared",
            "signin",
            "signout",
            "signup",
            "status",
            "tasks",
            "terms",
            "trash",
            "upload",
            "user",
            "username",
            "users",

            // Look like nobody or everybody
            "anonymous",
            "deleted",
            "everybody",
            "everyone",
            "guest",
            "nobody",
            "null",
            "undefined",
            "unknown");

    private ReservedUsernames() {}

    public static boolean contains(String username) {
        return looksLikeVeryPlace(username) || onlyLettersAndNumbers(username).equals(NAME_IN_EXAMPLES);
    }

    /** With a number behind it, such a name still looks like us. */
    static boolean looksLikeVeryPlace(String username) {
        String name = onlyLettersAndNumbers(username);

        return name.contains(OUR_NAME) || NAMES.contains(name);
    }

    private static String onlyLettersAndNumbers(String username) {
        return username.replaceAll("[_-]", "");
    }
}
