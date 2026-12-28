package com.veryplace.admin.internal.users;

import com.veryplace.account.User;

/**
 * One user in a list, with the numbers that show who uses the app a lot.
 *
 * @param sharedItems links, texts, secrets and shared files
 * @param opens how often people opened them since the start
 * @param usedBytes the space of all files, together with the trash
 */
record UserRowResponse(User user, long sharedItems, long opens, long files, long usedBytes) {}
