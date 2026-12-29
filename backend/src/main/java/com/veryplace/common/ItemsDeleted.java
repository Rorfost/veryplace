package com.veryplace.common;

import java.util.Collection;
import java.util.UUID;

/**
 * Items of a user are gone for good, such as notes after their time in the trash. Nobody can bring them back, so forget
 * where they were.
 *
 * <p>Use {@code @EventListener}, so this happens in the same transaction.
 *
 * @param itemIds always together with the owner, because the browser chooses the ID of a note
 */
public record ItemsDeleted(UUID accountId, Collection<UUID> itemIds) {}
