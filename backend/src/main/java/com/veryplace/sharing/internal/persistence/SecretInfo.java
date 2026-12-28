package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * What the owner sees of a secret. The content is never a part of it.
 *
 * @param label empty when the secret has no label
 * @param openedAt empty when nobody opened it
 */
public record SecretInfo(UUID sharedItemId, String label, Instant openedAt) {}
