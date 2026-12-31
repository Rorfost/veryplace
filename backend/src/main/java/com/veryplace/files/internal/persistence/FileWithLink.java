package com.veryplace.files.internal.persistence;

import java.util.UUID;

/**
 * A file, and one link to a file with the same content.
 *
 * @param isBlockedForever we blocked this content, and its link is gone together with the account of the owner
 */
public record FileWithLink(UUID fileId, UUID linkId, boolean isBlockedForever) {}
