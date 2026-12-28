package com.veryplace.admin.internal.access;

import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Remembers in the login of one browser when the admin area was opened there, and when it was used last. So the area is
 * open only in this browser, and every logout also locks it.
 */
final class AdminLock {

    static final Duration LONGEST_BREAK = Duration.ofMinutes(30);
    static final Duration LONGEST_USE = Duration.ofHours(8);

    private static final String OPENED_AT = "admin-opened-at";
    private static final String USED_AT = "admin-used-at";

    private AdminLock() {}

    static void open(HttpSession login, Instant now) {
        login.setAttribute(OPENED_AT, now.toEpochMilli());
        login.setAttribute(USED_AT, now.toEpochMilli());
    }

    static void close(HttpSession login) {
        login.removeAttribute(OPENED_AT);
        login.removeAttribute(USED_AT);
    }

    /** Starts the break again. Returns false when the area is locked. */
    static boolean use(HttpSession login, Instant now) {
        if (findEnd(login, now).isEmpty()) {
            return false;
        }

        login.setAttribute(USED_AT, now.toEpochMilli());

        return true;
    }

    /** When the area locks by itself. Empty when it is already locked. */
    static Optional<Instant> findEnd(HttpSession login, Instant now) {
        if (!(login.getAttribute(OPENED_AT) instanceof Long openedAt)
                || !(login.getAttribute(USED_AT) instanceof Long usedAt)) {
            return Optional.empty();
        }

        Instant endOfBreak = Instant.ofEpochMilli(usedAt).plus(LONGEST_BREAK);
        Instant endOfUse = Instant.ofEpochMilli(openedAt).plus(LONGEST_USE);
        Instant end = endOfBreak.isBefore(endOfUse) ? endOfBreak : endOfUse;

        return Optional.of(end).filter(now::isBefore);
    }
}
