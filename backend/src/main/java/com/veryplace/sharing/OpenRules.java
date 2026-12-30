package com.veryplace.sharing;

import java.time.Instant;

/**
 * What a visitor may know about an item before opening it.
 *
 * @param opensAt it does not open before this time. Then the visitor may know nothing else. Empty when it is open
 * @param hasPassword the visitor must type a password
 * @param hasOpenLimit every open uses something up, so ask the visitor to click first
 */
public record OpenRules(Instant opensAt, boolean hasPassword, boolean hasOpenLimit) {}
