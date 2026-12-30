package com.veryplace.profiles.internal.persistence;

import com.veryplace.sharing.SharedItemKind;
import java.util.UUID;

/**
 * A thing that the user put on the page.
 *
 * @param linkId the link that visitors open. It can be gone now
 * @param thingId the same as the link for a short link and a text
 */
public record ProfileThing(UUID linkId, SharedItemKind kind, UUID thingId) {}
