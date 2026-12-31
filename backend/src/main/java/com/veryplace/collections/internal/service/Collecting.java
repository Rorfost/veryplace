package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectingRules;
import com.veryplace.sharing.ShareLink;

/**
 * How other people can add things to a collection. Only its owner sees it.
 *
 * @param link {@code null} until the owner starts it
 * @param waiting how many things wait for the owner
 */
public record Collecting(CollectingRules rules, ShareLink link, int waiting) {}
