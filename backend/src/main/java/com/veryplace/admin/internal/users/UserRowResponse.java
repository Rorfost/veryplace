package com.veryplace.admin.internal.users;

import com.veryplace.account.User;

/**
 * One user in a list, with the numbers that show who uses the app a lot.
 *
 * @param profile if everybody can see the profile, and the photo on it
 * @param sharedItems links, texts, secrets and shared files
 * @param opens how often people opened them since the start
 * @param usedBytes the space of all files, together with the trash
 */
record UserRowResponse(
        User user, UserProfileResponse profile, long sharedItems, long opens, long files, long usedBytes) {}
