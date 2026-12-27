package com.veryplace.sharing;

import java.util.UUID;

/**
 * The two most important numbers of one user, for a list of users.
 *
 * @param items everything that the user shares, also what nobody can open anymore
 * @param opens how often people opened it since the start
 */
public record SharingTotals(UUID accountId, long items, long opens) {}
