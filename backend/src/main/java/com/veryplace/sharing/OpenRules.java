package com.veryplace.sharing;

/**
 * What a visitor may know about an item before opening it.
 *
 * @param hasPassword the visitor must type a password
 * @param hasOpenLimit every open uses something up, so ask the visitor to click first
 */
public record OpenRules(boolean hasPassword, boolean hasOpenLimit) {}
