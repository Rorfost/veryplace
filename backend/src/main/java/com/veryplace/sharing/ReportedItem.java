package com.veryplace.sharing;

import java.util.UUID;

/**
 * Something that a visitor reports. Never show it to the visitor, who may not know the owner or where a link goes. It
 * never holds the content of a text, a secret or a file.
 *
 * @param ownerId empty when a guest shared it
 * @param path the public link without the domain that always works, also after a new name. Empty for a thing that only some
 *     people can open
 * @param status what visitors get now. After the owner deleted the account, everything is turned off
 * @param blockReason empty when VeryPlace did not stop it
 * @param targetUrl where a short link goes now. Empty for every other kind
 */
public record ReportedItem(
        UUID id,
        SharedItemKind kind,
        UUID ownerId,
        String path,
        SharedItemStatus status,
        BlockReason blockReason,
        boolean hasPassword,
        String targetUrl) {}
