package com.veryplace.account.internal.username;

import java.util.Set;

/**
 * Usernames that only {@link OurAccounts} can take. With another account, people could believe that VeryPlace itself is
 * writing.
 */
public final class ReservedUsernames {

    private static final String OUR_NAME = "veryplace";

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
        String onlyLettersAndNumbers = username.replaceAll("[_-]", "");

        return onlyLettersAndNumbers.contains(OUR_NAME) || NAMES.contains(onlyLettersAndNumbers);
    }
}
