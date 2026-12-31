package com.veryplace.collections.internal.service;

import java.util.Optional;
import java.util.UUID;

/**
 * {@code null} changes nothing.
 *
 * @param afterPlaceId the place right before the new one, also in another section. An empty one moves the thing to the
 *     start of its section
 * @param sectionId moves the thing to the end of this section. An empty one takes it out of its section
 */
public record PlaceChanges(Optional<UUID> afterPlaceId, Optional<UUID> sectionId, Boolean isPrivate) {}
