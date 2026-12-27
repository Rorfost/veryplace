package com.veryplace.sharing;

import java.util.UUID;

/**
 * Something that a visitor reports. Never show it to the visitor, who may not know the owner or where a link goes.
 *
 * @param ownerId empty when a guest shared it
 * @param targetUrl where a short link goes now. Empty for every other kind
 */
public record ReportedItem(UUID id, SharedItemKind kind, UUID ownerId, String targetUrl) {}
