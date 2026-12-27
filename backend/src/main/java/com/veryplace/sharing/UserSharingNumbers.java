package com.veryplace.sharing;

import java.util.List;

/**
 * How much one user shares, and how often others open it. What the user deleted does not count anymore.
 *
 * @param kinds one entry for each kind, also when the user has shared nothing of it
 * @param newOpens how often people opened something a short time ago
 */
public record UserSharingNumbers(List<SharedKindNumbers> kinds, long newOpens) {}
