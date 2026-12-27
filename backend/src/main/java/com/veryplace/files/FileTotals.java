package com.veryplace.files;

import java.util.UUID;

/**
 * The two most important numbers of one user, for a list of users.
 *
 * @param files what the user sees, without the trash
 * @param usedBytes the space of all files, together with the trash
 */
public record FileTotals(UUID accountId, long files, long usedBytes) {}
