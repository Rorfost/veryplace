package com.veryplace.sharing;

import java.util.List;

/**
 * How much people share, and how often others open it. What the owner deleted does not count anymore.
 *
 * @param kinds one entry for each kind, also when nobody has shared anything of it
 * @param itemsOfGuests how many of all items belong to people without an account
 * @param newOpens how often people opened something a short time ago
 */
public record SharingNumbers(List<SharedKindNumbers> kinds, long itemsOfGuests, long newOpens) {}
