package com.veryplace.sharing;

import java.util.UUID;

/**
 * Somebody opened a shared item and may see its parts now.
 *
 * @param itemId the shared item, so the link
 * @param contentId what the link opens, such as a collection
 * @param canEdit true when the owner lets everybody edit who has the link and a login
 */
public record Visit(UUID itemId, SharedItemKind kind, UUID ownerId, UUID contentId, boolean canEdit) {}
