package com.veryplace.tags;

import java.util.UUID;

/**
 * A user deleted a tag. Take it off all your items.
 *
 * <p>Use {@code @EventListener}, so this happens in the same transaction, and no item keeps a tag that is gone.
 */
public record TagDeleted(UUID tagId) {}
