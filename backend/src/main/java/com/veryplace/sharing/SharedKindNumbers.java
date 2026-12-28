package com.veryplace.sharing;

/**
 * The numbers of one kind, such as all links.
 *
 * @param items all of them, also those that nobody can open anymore
 * @param newItems how many of them people shared a short time ago
 * @param blockedItems how many of them VeryPlace stopped
 * @param opens how often people opened them since the start
 */
public record SharedKindNumbers(SharedItemKind kind, long items, long newItems, long blockedItems, long opens) {}
