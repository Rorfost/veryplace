package com.veryplace.sharing;

import java.util.UUID;

/**
 * Somebody opened a shared item and may see its parts now.
 *
 * @param itemId the shared item, so the link
 * @param contentId what the link opens, such as a collection
 */
public record Visit(UUID itemId, UUID ownerId, UUID contentId) {}
