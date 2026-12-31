package com.veryplace.files.internal.persistence;

import java.util.UUID;

/**
 * What a key opens.
 *
 * @param sharedItemId the link that the visitor opened
 * @param collectionId only when it is the link of a collection
 * @param fileId a file in this collection
 */
public record AllowedDownload(UUID sharedItemId, UUID collectionId, UUID fileId) {}
