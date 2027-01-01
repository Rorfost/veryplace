package com.veryplace.collections;

import java.util.UUID;

/**
 * Somebody saves an own copy of a collection of another person. It happens in the same transaction.
 *
 * @param collectionId the original
 * @param accountId who saves it
 */
public record CollectionSaved(UUID collectionId, UUID accountId) {}
