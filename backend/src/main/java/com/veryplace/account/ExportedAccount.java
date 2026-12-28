package com.veryplace.account;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * Everything that we know about a user, for the user. The password is missing, because we save only a code that nobody
 * can turn back.
 *
 * @param username empty until the user chooses one
 * @param oldUsernames links with them still work. The last one is first
 * @param theme empty until the user chooses one
 * @param timeZone empty until we know it
 */
public record ExportedAccount(
        String name,
        String email,
        Instant createdAt,
        String username,
        List<String> oldUsernames,
        boolean hasPassword,
        boolean canLogInWithGoogle,
        String theme,
        ZoneId timeZone) {}
