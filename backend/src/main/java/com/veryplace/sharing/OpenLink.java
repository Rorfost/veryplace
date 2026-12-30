package com.veryplace.sharing;

import java.util.UUID;

/**
 * A link that other people can open now, for its owner.
 *
 * @param contentId what it opens, such as a note. Empty for a kind that exists only with its link, and for a file
 */
public record OpenLink(SharedItem item, SharedItemKind kind, UUID contentId) {}
